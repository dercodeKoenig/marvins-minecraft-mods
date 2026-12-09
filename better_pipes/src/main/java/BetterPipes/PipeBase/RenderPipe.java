package BetterPipes.PipeBase;

import ARLib.obj.Face;
import ARLib.obj.ModelFormatException;
import ARLib.obj.WavefrontObject;
import AgeOfSteam.Blocks.Mechanics.CrankShaft.BlockCrankShaftBase;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.Arrays;

import static AgeOfSteam.Static.TPS;
import static net.minecraft.client.renderer.RenderStateShard.*;
import static net.minecraft.client.renderer.RenderType.TRANSIENT_BUFFER_SIZE;

/**
 * Renders the fluid inside a pipe block (centre + six connection arms) from a cached VBO,
 * and the pump parts (crankshaft / auto pump) through the normal buffer source.
 *
 * Geometry rules that keep the fluid free of z-fighting:
 *  - The centre section always ends at +-CORE, and every arm starts at +-CORE. They never overlap.
 *  - At every junction plane (centre/arm, arm/neighbour arm) only the WIDER side draws a ring face
 *    around the narrower side's opening, so two coplanar faces never cover the same area.
 *  - Gravity-settled fluid uses one shared level function, so the wall at a junction is drawn only
 *    by the side whose fluid is higher.
 */
public class RenderPipe implements BlockEntityRenderer<EntityPipe> {

    /** Position, Color, UV0, UV1 (overlay), UV2 (light), Normal. */
    private static final VertexFormat FLUID_FORMAT =
            VertexFormat.builder()
                    .add("Position", VertexFormatElement.POSITION)
                    .add("Color", VertexFormatElement.COLOR)
                    .add("UV0", VertexFormatElement.UV0)
                    .add("UV1", VertexFormatElement.UV1)
                    .add("UV2", VertexFormatElement.UV2)
                    .add("Normal", VertexFormatElement.NORMAL)
                    .build();

    static final float EPS = 0.01f;
    /** Minimum / maximum half-width of a centred fluid column. */
    static final float W_MIN = 0.02f;
    static final float W_MAX = 0.25f - EPS;

    /** Inner extent of the pipe core. The centre ends here, arms start here. */
    private static final float CORE = 0.25f - EPS;
    /** Bottom of gravity-settled fluid. */
    private static final float FLOOR = -CORE;
    /** Minimum depth of settled fluid so a trickle stays visible. */
    private static final float MIN_DEPTH = 5 * EPS;
    private static final float ARM_END = 0.5f;
    private static final float TANK_EXTENSION = 0.125f;
    /** Tolerance for "is this strictly wider / higher" comparisons. */
    private static final float TOL = 1e-4f;
    private static final int FLUID_OVERLAY = 0;

    private static final Direction[] HORIZONTAL = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};
    private static final Direction[] VERTICAL = {Direction.UP, Direction.DOWN};

    private static final WavefrontObject PIPE_PUMP;

    static {
        try {
            PIPE_PUMP = new WavefrontObject(
                    ResourceLocation.fromNamespaceAndPath("betterpipes", "models/block/pipe_pump.obj"));
        } catch (ModelFormatException ex) {
            throw new RuntimeException(ex);
        }
    }

    private final RenderType pumpRenderType;

    public RenderPipe(BlockEntityRendererProvider.Context context) {
        this.pumpRenderType = RenderType.entitySolid(
                ResourceLocation.fromNamespaceAndPath("betterpipes", "textures/block/crankshaft_pump.png"));
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Small value types
    // ──────────────────────────────────────────────────────────────────────────

    /** Sprite UV rectangle plus tint. */
    private record Mat(float u0, float u1, float v0, float v1, int color) {
        static Mat still(EntityPipe.FluidRenderData d) {
            TextureAtlasSprite s = d.spriteStill;
            return new Mat(s.getU0(), s.getU1(), s.getV0(), s.getV1(), d.color);
        }

        static Mat flowing(EntityPipe.FluidRenderData d) {
            TextureAtlasSprite s = d.spriteFLowing;
            return new Mat(s.getU0(), s.getU1(), s.getV0(), s.getV1(), d.color);
        }

        Mat withV(float newV0, float newV1) {
            return new Mat(u0, u1, newV0, newV1, color);
        }

        float vRange() {
            return v1 - v0;
        }
    }

    /**
     * How the texture is laid onto a face. The face has two in-plane axes A and B.
     * uFromA: u follows A and v follows B (otherwise swapped). flipV: v runs backwards.
     */
    private record Layout(boolean uFromA, boolean flipV) {
        static final Layout STILL = new Layout(true, false);
    }

    /** Axis-aligned box in block-centre space. */
    private record Box(float x0, float x1, float y0, float y1, float z0, float z1) {
        float min(Direction.Axis a) {
            return switch (a) {
                case X -> x0;
                case Y -> y0;
                case Z -> z0;
            };
        }

        float max(Direction.Axis a) {
            return switch (a) {
                case X -> x1;
                case Y -> y1;
                case Z -> z1;
            };
        }

        Box withY(float newY0, float newY1) {
            return new Box(x0, x1, newY0, newY1, z0, z1);
        }

        /** Box running from lo to hi along `axis`, with a square cross-section of half-width w. */
        static Box along(Direction.Axis axis, float lo, float hi, float w) {
            return switch (axis) {
                case X -> new Box(lo, hi, -w, w, -w, w);
                case Y -> new Box(-w, w, lo, hi, -w, w);
                case Z -> new Box(-w, w, -w, w, lo, hi);
            };
        }
    }

    private enum ArmFlow {NONE, INWARD, OUTWARD}

    // ──────────────────────────────────────────────────────────────────────────
    // Face geometry helpers
    // ──────────────────────────────────────────────────────────────────────────

    /**
     * In-plane axes of a face, chosen so that A x B points along the face normal.
     * That makes the corner order (a0,b0) (a1,b0) (a1,b1) (a0,b1) counter-clockwise seen from outside.
     */
    private static Direction.Axis axisA(Direction face) {
        return switch (face) {
            case EAST, NORTH -> Direction.Axis.Y;
            case WEST, UP -> Direction.Axis.Z;
            case DOWN, SOUTH -> Direction.Axis.X;
        };
    }

    private static Direction.Axis axisB(Direction face) {
        return switch (face) {
            case EAST, DOWN -> Direction.Axis.Z;
            case WEST, SOUTH -> Direction.Axis.Y;
            case UP, NORTH -> Direction.Axis.X;
        };
    }

    /**
     * Texture layout for a face of a section that carries fluid in direction `flow`.
     * The flowing texture's v axis always increases along the flow.
     * End walls (faces the flow runs through) scroll downward on the downstream wall and upward on the upstream wall.
     */
    private static Layout flowLayout(Direction face, Direction flow) {
        Direction.Axis fa = flow.getAxis();
        boolean forward = flow.getAxisDirection() == Direction.AxisDirection.POSITIVE;
        if (fa == axisA(face)) return new Layout(false, !forward);
        if (fa == axisB(face)) return new Layout(true, !forward);

        boolean downstream = face == flow;
        if (axisA(face) == Direction.Axis.Y) return new Layout(false, downstream);
        if (axisB(face) == Direction.Axis.Y) return new Layout(true, downstream);
        return Layout.STILL;
    }

    private static Layout layout(Direction face, @Nullable Direction flow) {
        return flow == null ? Layout.STILL : flowLayout(face, flow);
    }

    /** Emits quads into a vertex consumer. */
    private static final class Painter {
        private final VertexConsumer vc;
        private final int light;
        private final int overlay;
        private final float[] pos = new float[3];

        Painter(VertexConsumer vc, int light, int overlay) {
            this.vc = vc;
            this.light = light;
            this.overlay = overlay;
        }

        /** One whole face of a box, texture stretched across it. */
        void face(Box box, Direction f, Mat m, Layout lay) {
            Direction.Axis na = f.getAxis(), a = axisA(f), b = axisB(f);
            float plane = f.getAxisDirection() == Direction.AxisDirection.POSITIVE ? box.max(na) : box.min(na);
            float a0 = box.min(a), a1 = box.max(a), b0 = box.min(b), b1 = box.max(b);
            if (a1 - a0 <= 0 || b1 - b0 <= 0) return;
            quad(f, plane, a0, a1, b0, b1, 0, 1, 0, 1, m, lay);
        }

        /**
         * A face with a square hole of half-size `hole`, centred on the face. Texture coordinates
         * follow world position so the ring lines up with a full face drawn from the same material.
         */
        void ring(Box box, Direction f, float hole, Mat m) {
            if (hole <= 0) {
                face(box, f, m, Layout.STILL);
                return;
            }
            Direction.Axis na = f.getAxis(), a = axisA(f), b = axisB(f);
            float plane = f.getAxisDirection() == Direction.AxisDirection.POSITIVE ? box.max(na) : box.min(na);
            float a0 = box.min(a), a1 = box.max(a), b0 = box.min(b), b1 = box.max(b);
            if (hole >= a1 || -hole <= a0 || hole >= b1 || -hole <= b0) return; // hole swallows the face

            float tal = (-hole - a0) / (a1 - a0), tah = (hole - a0) / (a1 - a0);
            float tbl = (-hole - b0) / (b1 - b0), tbh = (hole - b0) / (b1 - b0);
            Layout lay = Layout.STILL;
            quad(f, plane, a0, -hole, b0, b1, 0, tal, 0, 1, m, lay);
            quad(f, plane, hole, a1, b0, b1, tah, 1, 0, 1, m, lay);
            quad(f, plane, -hole, hole, b0, -hole, tal, tah, 0, tbl, m, lay);
            quad(f, plane, -hole, hole, hole, b1, tal, tah, tbh, 1, m, lay);
        }

        /** Draws a ring only if this section is wider than whatever it meets (the other side draws otherwise). */
        void capIfWider(Box box, Direction f, float ownWidth, float otherWidth, Mat m) {
            if (ownWidth - otherWidth > TOL) ring(box, f, otherWidth, m);
        }

        /** Open-ended tube: every face except the two along `axis`. `flow` may be null for still fluid. */
        void tube(Box box, Direction.Axis axis, Mat m, @Nullable Direction flow) {
            for (Direction f : Direction.values()) {
                if (f.getAxis() == axis) continue;
                face(box, f, m, layout(f, flow));
            }
        }

        /**
         * Gravity-settled fluid in a horizontal section: top, bottom and four walls.
         * wallBottom (indexed by Direction.get2DDataValue) is where each wall starts; a wall facing a junction
         * only covers the part where this side's fluid is higher than the other side's.
         */
        void settledBox(Box box, Mat m, @Nullable Direction flow, float[] wallBottom) {
            face(box, Direction.UP, m, layout(Direction.UP, flow));
            face(box, Direction.DOWN, m, layout(Direction.DOWN, flow));
            for (Direction d : HORIZONTAL) {
                float bottom = Math.max(wallBottom[d.get2DDataValue()], box.y0());
                if (box.y1() - bottom > TOL)
                    face(box.withY(bottom, box.y1()), d, m, layout(d, flow));
            }
        }

        private void quad(Direction f, float plane,
                          float a0, float a1, float b0, float b1,
                          float ta0, float ta1, float tb0, float tb1,
                          Mat m, Layout lay) {
            corner(f, plane, a0, b0, ta0, tb0, m, lay);
            corner(f, plane, a1, b0, ta1, tb0, m, lay);
            corner(f, plane, a1, b1, ta1, tb1, m, lay);
            corner(f, plane, a0, b1, ta0, tb1, m, lay);
        }

        private void corner(Direction f, float plane, float a, float b,
                            float ta, float tb, Mat m, Layout lay) {
            pos[f.getAxis().ordinal()] = plane;
            pos[axisA(f).ordinal()] = a;
            pos[axisB(f).ordinal()] = b;

            float tu = lay.uFromA() ? ta : tb;
            float tv = lay.uFromA() ? tb : ta;
            if (lay.flipV()) tv = 1f - tv;
            float u = m.u0() + (m.u1() - m.u0()) * tu;
            float v = m.v0() + (m.v1() - m.v0()) * tv;

            vc.addVertex(pos[0], pos[1], pos[2])
                    .setColor(m.color()).setUv(u, v)
                    .setOverlay(overlay).setLight(light)
                    .setNormal(f.getStepX(), f.getStepY(), f.getStepZ());
        }
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Fill / width / level helpers
    // ──────────────────────────────────────────────────────────────────────────

    /** Maps a fill fraction [0,1] to the half-width of a centred fluid column. */
    private static float halfWidth(float fill) {
        return W_MIN + (W_MAX - W_MIN) * fill;
    }

    private static float fillOf(FluidTank t) {
        return (float) t.getFluidAmount() / t.getCapacity();
    }

    /** Half-width of the column a tank draws, 0 when empty (nothing there to be wider than). */
    private static float widthOf(FluidTank t) {
        return t.isEmpty() ? 0f : halfWidth(fillOf(t));
    }

    /** Same, for an arbitrary neighbouring handler. No handler counts as "full" (no cap). */
    private static float neighbourWidth(@Nullable IFluidHandler h) {
        if (h == null || h.getTanks() <= 0) return W_MAX;
        int capacity = h.getTankCapacity(0);
        if (capacity <= 0) return W_MAX;
        int amount = h.getFluidInTank(0).getAmount();
        return amount <= 0 ? 0f : halfWidth((float) amount / capacity);
    }

    /** Width at the junction with the connection on side d (0 if there is no fluid-carrying connection). */
    private static float junctionWidth(EntityPipe tile, BlockState state, Direction d) {
        PipeConnection c = tile.connections.get(d);
        return c.isEnabled(state) ? widthOf(c.tank) : 0f;
    }

    /** Fluid surface height for gravity-settled fluid. The single source of truth for every section. */
    private static float settledLevel(float fill) {
        if (fill <= 0f) return FLOOR;
        return FLOOR + Math.max(MIN_DEPTH, 0.5f * fill - 2 * EPS);
    }

    public static boolean shouldRenderCentered(Fluid f) {
        return f.getFluidType().isLighterThanAir();
    }

    private static ArmFlow armFlow(PipeConnection c) {
        if (c.getsInputFromOutside && !c.getsInputFromInside) return ArmFlow.INWARD;
        if (!c.getsInputFromOutside && c.getsInputFromInside) return ArmFlow.OUTWARD;
        return ArmFlow.NONE;
    }

    /**
     * Direction the centre fluid should animate in, or null for still. A single outgoing connection wins,
     * otherwise a single incoming one.
     */
    @Nullable
    private static Direction centerFlow(EntityPipe tile, BlockState state, Direction... dirs) {
        Direction out = null, in = null;
        int numOut = 0, numIn = 0;
        for (Direction d : dirs) {
            PipeConnection c = tile.connections.get(d);
            if (!c.isEnabled(state)) continue;
            if (c.getsInputFromInside) {
                out = d;
                numOut++;
            }
            if (c.getsInputFromOutside) {
                in = d.getOpposite();
                numIn++;
            }
        }
        if (numOut == 1) return out;
        if (numIn == 1) return in;
        return null;
    }

    private static boolean tankExtended(EntityPipe tile, Direction dir) {
        return switch (dir) {
            case WEST -> tile.tankWest;
            case EAST -> tile.tankEast;
            case NORTH -> tile.tankNorth;
            case SOUTH -> tile.tankSouth;
            default -> false;
        };
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Fluid mesh building
    // ──────────────────────────────────────────────────────────────────────────

    public static void renderFluids(EntityPipe tile, VertexConsumer vc, int light, int overlay) {
        BlockState state = tile.getLevel().getBlockState(tile.getBlockPos());
        if (!(state.getBlock() instanceof BlockPipe)) return;

        Painter p = new Painter(vc, light, overlay);
        if (!tile.tank.isEmpty()) renderCenter(p, tile, state);
        for (Direction d : Direction.values()) renderArm(p, tile, state, d);
    }

    private static void renderCenter(Painter p, EntityPipe tile, BlockState state) {
        Mat still = Mat.still(tile.renderData);
        Mat flowing = Mat.flowing(tile.renderData);
        float fill = fillOf(tile.tank);

        boolean hasHorizontal = false;
        for (Direction d : HORIZONTAL) hasHorizontal |= tile.connections.get(d).isEnabled(state);

        if (!hasHorizontal) {
            renderVerticalCenter(p, tile, state, still, flowing, fill);
        } else if (!shouldRenderCentered(tile.tank.getFluid().getFluid())) {
            renderSettledCenter(p, tile, state, still, flowing, fill);
        } else {
            renderCenteredCenter(p, tile, state, still, flowing, fill);
        }
    }

    /** No horizontal connections: a plain vertical column. */
    private static void renderVerticalCenter(Painter p, EntityPipe tile, BlockState state,
                                             Mat still, Mat flowing, float fill) {
        float w = halfWidth(fill);
        Box box = Box.along(Direction.Axis.Y, -CORE, CORE, w);

        Direction flow = centerFlow(tile, state, VERTICAL);
        p.tube(box, Direction.Axis.Y, flow == null ? still : flowing, flow);

        for (Direction end : VERTICAL)
            p.capIfWider(box, end, w, junctionWidth(tile, state, end), still);
    }

    /** Horizontal connections, heavy fluid: settles at the bottom of the block. */
    private static void renderSettledCenter(Painter p, EntityPipe tile, BlockState state,
                                            Mat still, Mat flowing, float fill) {
        float level = settledLevel(fill);
        Box box = new Box(-CORE, CORE, FLOOR, level, -CORE, CORE);

        float[] wallBottom = new float[4];
        for (Direction d : HORIZONTAL) {
            PipeConnection c = tile.connections.get(d);
            wallBottom[d.get2DDataValue()] =
                    (c.isEnabled(state) && !c.tank.isEmpty()) ? settledLevel(fillOf(c.tank)) : FLOOR;
        }

        Direction flow = centerFlow(tile, state, HORIZONTAL);
        p.settledBox(box, flow == null ? still : flowing, flow, wallBottom);

        // Column between the settled surface and an upward connection, only while fluid is moving through it.
        PipeConnection up = tile.connections.get(Direction.UP);
        if (up.isEnabled(state) && CORE - level > TOL) {
            ArmFlow af = armFlow(up);
            if (af != ArmFlow.NONE) {
                float w = halfWidth(fill);
                Box column = Box.along(Direction.Axis.Y, level, CORE, w);
                p.tube(column, Direction.Axis.Y, flowing, af == ArmFlow.OUTWARD ? Direction.UP : Direction.DOWN);
                p.capIfWider(column, Direction.UP, w, widthOf(up.tank), still);
            }
        }
    }

    /** Horizontal connections, lighter-than-air fluid: a cube in the middle with a centred stub per connection. */
    private static void renderCenteredCenter(Painter p, EntityPipe tile, BlockState state,
                                             Mat still, Mat flowing, float fill) {
        float w = halfWidth(fill);
        Box cube = new Box(-w, w, -w, w, -w, w);

        // Texture continuity: arm(in) | stub(in) | cube | stub(out) | arm(out)
        float stubV = 0.5f - 2 * w;
        float range = flowing.vRange();
        Mat stubIn = flowing.withV(flowing.v0(), flowing.v0() + stubV * range);
        Mat stubOut = flowing.withV(flowing.v1() - stubV * range, flowing.v1());
        Mat cubeMat = flowing.withV(flowing.v0() + stubV * range, flowing.v1() - stubV * range);

        boolean[] hasStub = new boolean[6];
        for (Direction d : Direction.values()) {
            PipeConnection c = tile.connections.get(d);
            if (!c.isEnabled(state) || c.tank.isEmpty()) continue;
            hasStub[d.ordinal()] = true;

            float lo = d.getAxisDirection() == Direction.AxisDirection.POSITIVE ? w : -CORE;
            float hi = d.getAxisDirection() == Direction.AxisDirection.POSITIVE ? CORE : -w;
            Box stub = Box.along(d.getAxis(), lo, hi, w);

            switch (armFlow(c)) {
                case INWARD -> p.tube(stub, d.getAxis(), stubIn, d.getOpposite());
                case OUTWARD -> p.tube(stub, d.getAxis(), stubOut, d);
                case NONE -> p.tube(stub, d.getAxis(), still, null);
            }
            p.capIfWider(stub, d, w, widthOf(c.tank), still);
        }

        // Cube walls: only where no stub is attached (a stub is open into the cube).
        Direction flow = centerFlow(tile, state, Direction.values());
        for (Direction f : Direction.values()) {
            if (hasStub[f.ordinal()]) continue;
            boolean parallel = flow != null && f.getAxis() != flow.getAxis();
            if (parallel) p.face(cube, f, cubeMat, flowLayout(f, flow));
            else p.face(cube, f, still, Layout.STILL);
        }
    }

    /** One connection arm, from the core out to the block face (or to the end of an attached tank). */
    private static void renderArm(Painter p, EntityPipe tile, BlockState state, Direction dir) {
        PipeConnection conn = tile.connections.get(dir);
        if (!conn.isEnabled(state) || conn.tank.isEmpty()) return;

        Mat still = Mat.still(conn.renderData);
        Mat flowing = Mat.flowing(conn.renderData);
        float halfV = 0.5f * flowing.vRange();

        Mat mat = still;
        Direction flow = null;
        switch (armFlow(conn)) {
            case INWARD -> {
                mat = flowing.withV(flowing.v0() + halfV, flowing.v1());
                flow = dir.getOpposite();
            }
            case OUTWARD -> {
                mat = flowing.withV(flowing.v0(), flowing.v1() - halfV);
                flow = dir;
            }
            case NONE -> {
            }
        }

        float fill = fillOf(conn.tank);
        IFluidHandler neighbour = conn.neighborFluidHandler();

        float extension = tankExtended(tile, dir) ? TANK_EXTENSION : 0f;
        boolean positive = dir.getAxisDirection() == Direction.AxisDirection.POSITIVE;
        float lo = positive ? CORE : -ARM_END - extension;
        float hi = positive ? ARM_END + extension : -CORE;

        boolean horizontal = dir.getAxis() != Direction.Axis.Y;
        if (horizontal && !shouldRenderCentered(conn.tank.getFluid().getFluid())) {
            float level = settledLevel(fill);
            Box box = dir.getAxis() == Direction.Axis.X
                    ? new Box(lo, hi, FLOOR, level, -CORE, CORE)
                    : new Box(-CORE, CORE, FLOOR, level, lo, hi);

            float[] wallBottom = new float[4];
            Arrays.fill(wallBottom, FLOOR);
            // inner end: meets the centre
            if (!tile.tank.isEmpty())
                wallBottom[dir.getOpposite().get2DDataValue()] = settledLevel(fillOf(tile.tank));
            // outer end: meets a neighbouring pipe, if any
            if (neighbour instanceof PipeConnection nc && !nc.tank.isEmpty())
                wallBottom[dir.get2DDataValue()] = settledLevel(fillOf(nc.tank));

            p.settledBox(box, mat, flow, wallBottom);
            return;
        }

        float w = halfWidth(fill);
        Box box = Box.along(dir.getAxis(), lo, hi, w);
        p.tube(box, dir.getAxis(), mat, flow);
        p.capIfWider(box, dir, w, neighbourWidth(neighbour), still);                  // outer end
        p.capIfWider(box, dir.getOpposite(), w, widthOf(tile.tank), still);           // inner end
    }

    // ──────────────────────────────────────────────────────────────────────────
    // BlockEntityRenderer entry point
    // ──────────────────────────────────────────────────────────────────────────

    @Override
    public void render(EntityPipe tile, float partialTick, PoseStack stack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        if (tile.vertexBuffer == null) return; // render-thread init hasn't run yet

        if (tile.requiresMeshUpdate || packedLight != tile.lastLight) {
            rebuildFluidMesh(tile, packedLight);
            tile.lastLight = packedLight;
            tile.requiresMeshUpdate = false;
        }

        renderPumps(tile, partialTick, stack, bufferSource, packedLight, packedOverlay);

        if (tile.hasFluidMesh) drawFluidMesh(tile, stack);
    }

    private static void rebuildFluidMesh(EntityPipe tile, int packedLight) {
        try (ByteBufferBuilder buffer = new ByteBufferBuilder(TRANSIENT_BUFFER_SIZE)) {
            BufferBuilder bb = new BufferBuilder(buffer, VertexFormat.Mode.QUADS, FLUID_FORMAT);
            renderFluids(tile, bb, packedLight, FLUID_OVERLAY);
            MeshData mesh = bb.build();
            tile.hasFluidMesh = mesh != null;
            if (mesh != null) {
                tile.vertexBuffer.bind();
                tile.vertexBuffer.upload(mesh); // closes the mesh
            }
        }
    }

    private static void drawFluidMesh(EntityPipe tile, PoseStack stack) {
        LEQUAL_DEPTH_TEST.setupRenderState();
        LIGHTMAP.setupRenderState();
        RENDERTYPE_ENTITY_TRANSLUCENT_SHADER.setupRenderState();
        TRANSLUCENT_TRANSPARENCY.setupRenderState();

        // Still and flowing sprites live in the same atlas.
        RenderSystem.setShaderTexture(0, tile.renderData.spriteFLowing.atlasLocation());
        ShaderInstance shader = RenderSystem.getShader();
        Matrix4f modelView = new Matrix4f(RenderSystem.getModelViewMatrix())
                .mul(stack.last().pose())
                .translate(0.5f, 0.5f, 0.5f);
        shader.setDefaultUniforms(VertexFormat.Mode.QUADS, modelView,
                RenderSystem.getProjectionMatrix(), Minecraft.getInstance().getWindow());
        shader.apply();
        tile.vertexBuffer.bind();
        tile.vertexBuffer.draw();
        shader.clear();
        VertexBuffer.unbind();

        TRANSLUCENT_TRANSPARENCY.clearRenderState();
        RENDERTYPE_ENTITY_TRANSLUCENT_SHADER.clearRenderState();
        LIGHTMAP.clearRenderState();
        LEQUAL_DEPTH_TEST.clearRenderState();
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Pump parts (drawn through the normal buffer source, no VBOs)
    // ──────────────────────────────────────────────────────────────────────────

    private void renderPumps(EntityPipe tile, float partialTick, PoseStack stack,
                             MultiBufferSource bufferSource, int light, int overlay) {
        boolean crankPump = tile.crankShaftSide != null && tile.hasAnyExtractionConnections;
        boolean autoPump = tile.pumpUpgradeSide != null;
        if (!crankPump && !autoPump) return;

        VertexConsumer vc = bufferSource.getBuffer(pumpRenderType);
        double angle = Math.toRadians(tile.myMechanicalBlock.currentRotation)
                + tile.myMechanicalBlock.internalVelocity / TPS * partialTick;

        if (crankPump) {
            double a = tile.crankShaftSide == Direction.DOWN ? angle - Math.PI / 2.0 : angle;
            renderPumpAssembly(tile, stack, vc, tile.crankShaftSide, a, light, overlay, true);
        }
        if (autoPump) {
            renderPumpAssembly(tile, stack, vc, tile.pumpUpgradeSide, angle, light, overlay, false);
        }

        // The fluid mesh is drawn immediately and writes depth. Flush the (solid) pump first so it
        // is already in the framebuffer and the translucent fluid blends over it correctly.
        if (bufferSource instanceof MultiBufferSource.BufferSource bs) bs.endBatch(pumpRenderType);
    }

    private static Quaternionf rot(float x, float y, float z, float degrees) {
        return new Quaternionf().fromAxisAngleDeg(x, y, z, degrees);
    }

    private static void drawGroup(PoseStack stack, VertexConsumer vc, String group, int light, int overlay) {
        for (Face face : PIPE_PUMP.groupObjects.get(group).faces)
            face.addFaceForRender(stack, vc, light, overlay, 0xffffffff);
    }

    /**
     * Crank-driven pump (drawArm = true) or self-powered auto pump (drawArm = false).
     * The auto pump has no crankshaft to reach, so its connecting rod would float and is skipped.
     */
    private static void renderPumpAssembly(EntityPipe tile, PoseStack stack, VertexConsumer vc,
                                           Direction side, double angleRad,
                                           int light, int overlay, boolean drawArm) {
        stack.pushPose();
        stack.translate(0.5, 0.5, 0.5);

        float yRot = switch (side) {
            case WEST -> 0f;
            case EAST -> 180f;
            case SOUTH -> 90f;
            case NORTH -> 270f;
            default -> 0f; // UP / DOWN
        };
        stack.mulPose(rot(0f, 1f, 0f, yRot));

        if (side == Direction.DOWN) {
            stack.mulPose(rot(0f, 0f, 1f, 90f));
            BlockState below = tile.getLevel().getBlockState(tile.getBlockPos().below());
            if (below.getBlock() instanceof BlockCrankShaftBase
                    && below.getValue(BlockCrankShaftBase.ROTATION_AXIS) == Direction.Axis.X)
                stack.mulPose(rot(1f, 0f, 0f, 90f));
        } else if (side == Direction.UP) {
            stack.mulPose(rot(0f, 0f, 1f, -90f));
        }

        // Crank oscillation geometry.
        float crankR = 0.075f;
        double armLength = 0.8;
        float xRotMul = switch (side) {
            case SOUTH, WEST -> -1f;
            default -> 1f;
        };
        if (side.getAxis() == Direction.Axis.Y) xRotMul = -xRotMul;

        float txX = -1f + (float) Math.sin(angleRad) * crankR * xRotMul;
        float txY = (float) Math.cos(angleRad) * crankR;
        double armAngle = Math.asin(txY / armLength);

        if (drawArm) {
            stack.pushPose();
            stack.translate(txX, txY, 0f);
            stack.mulPose(rot(0f, 0f, 1f, 180f - (float) Math.toDegrees(armAngle)));
            drawGroup(stack, vc, "arm", light, overlay);
            stack.popPose();
        }

        // Moving inner cube.
        float pumpX = -0.24f + (float) (txX + Math.cos(armAngle) * armLength) * 0.6f;
        stack.pushPose();
        stack.translate(pumpX, 0f, 0f);
        stack.scale(1f, 0.75f, 0.75f);
        drawGroup(stack, vc, "base", light, overlay);
        stack.popPose();

        // Static outer shell.
        stack.pushPose();
        stack.translate(-0.3f, 0f, 0f);
        drawGroup(stack, vc, "base", light, overlay);
        stack.popPose();

        stack.popPose();
    }
}