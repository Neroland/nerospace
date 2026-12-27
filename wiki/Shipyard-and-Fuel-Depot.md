# Shipyard, Control Room and Fuel Depot

Three modules turn an [Orbital Station](Orbital-Stations) into a working port: build rockets in space, run your
satellites from one room, and refuel whatever docks.

![A station with the Shipyard on the left, the Control Room on the right and the Fuel Depot in front](images/station_modules.jpg)

You build them like every other module: open the **Station Console**, go to **Build** and pay with the blocks listed.

| Module | Cost |
| --- | --- |
| Shipyard | 48 Truss, 24 Hull Plating, 32 Station Floor, 8 Titanium Ingot, 1 Shipyard Fabricator |
| Control Room | 48 Hull Plating, 12 Hull Window, 24 Station Floor, 10 Mission Display, 1 Ground Station |
| Fuel Depot | 24 Station Floor, 24 Truss, 4 Titanium Ingot, 8 Fuel Depot Tank |

Each one works only while it is **powered**. Build a Solar Wing and keep the module switched on in the console.

## The Shipyard

![The Shipyard's truss slipway with the Shipyard Fabricator at its end](images/shipyard.jpg)

An open slipway with a **Shipyard Fabricator** at its end. There is no air here, so keep your suit on.

The fabricator builds rockets of all four tiers, the Cargo Rocket and the three [satellites](Satellites). It uses the
same parts as the crafting table, about a quarter fewer of them, rounded up to whole items.

![The Shipyard Fabricator screen](images/shipyard_fabricator_screen.jpg)

1. Pick a build with the arrows. The list shows each part and how many you have put in.
2. Put the parts in the slots, by hand or with pipes. Pipes bring only what the chosen build still needs.
3. Give the block energy. It uses 100 FE a tick.
4. Press **Build** and collect the result from the slot on the right, by hand or with pipes.

A pause never loses your parts. A comparator reads how far the build is. The station's owner and members choose what
gets built.

## The Control Room

![The Control Room with its Mission Displays and Ground Station](images/control_room.jpg)

An airtight room with a wall of **Mission Displays** around a **Ground Station**. From here you reach satellites over
every world you have visited, instead of only the planet you stand on. See [Satellites](Satellites).

## The Fuel Depot

![The Fuel Depot beside the dock](images/fuel_depot.jpg)

Eight **Fuel Depot Tanks** beside the dock. Each holds 64,000 mB of rocket fuel. Tanks that touch share their fuel, up
to 64 together, so you can fill or empty any one of them. Fill them with pipes, or put Rocket Fuel Canisters in the slot.

![The Fuel Depot screen](images/fuel_depot_screen.jpg)

While the module is powered, it refuels the rockets docked at the station by itself: 200 mB a tick, shared between them.

You can use the tanks as plain fuel storage anywhere else too. They do not refuel rockets there. Breaking a tank loses
its share of the fuel.

## Recipes

| Item | Pattern | Parts |
| --- | --- | --- |
| Shipyard Fabricator | `TST` / `RCR` / `TBT` | `T` Titanium Ingot, `S` Smithing Table, `R` Block of Redstone, `C` [Launch Controller](Launch-Controller), `B` [Block of Nerosteel](Block-of-Nerosteel) |
| Fuel Depot Tank (2) | `TUT` / `UFU` / `TUT` | `T` Titanium Ingot, `U` Truss, `F` [Fuel Tank](Fuel-Tank) |

The Ground Station and the Mission Display are on the [Satellites](Satellites#recipes) page.

## Settings

The discount, the size of a tank and the refuelling speed are server settings: see
[Configuration](Configuration#stations).
