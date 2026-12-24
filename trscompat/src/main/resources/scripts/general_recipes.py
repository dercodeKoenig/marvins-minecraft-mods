from gen_recipes import addshapeless, add_to_tag

# Gear + gear bushing -> gear (shapeless).
addshapeless("bushed_iron_gear", ["#c:gears/iron", "railcraft:bushing_gear"], "railcraft:iron_gear")
addshapeless("bushed_steel_gear", ["#c:gears/steel", "railcraft:bushing_gear"], "railcraft:steel_gear")

# clay plate to make plate cast
addshapeless("clay_plate", ["immersiveengineering:hammer", "#c:clay"], "trscompat:clay_plate")
add_to_tag("c:plates", "trscompat:clay_plate")
