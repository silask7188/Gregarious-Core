# Gregarious-Core KubeJS Documentation

Gregarious-Core exposes custom block types and recipe types to **KubeJS** for creating biological spreading networks. 

---

## 1. Colony Blocks (`gregarious:colony`)
A colony block is the core heart of a biological network. It stores items, fluids, and energy, processes them into fuel, and supports the network growth.

### Startup Builder Methods
These methods are configured under the `StartupEvents.registry('block', ...)` event:
* **`.spreadsTunnel(String blockId)`**  
  * **Description**: Sets the block ID of the tunnel block placed when spreading.
* **`.maxBlocks(Integer max)`**  
  * **Description**: The maximum number of block positions in the network that can be supported by this colony (default: `100`).
* **`.tickRate(Integer rate)`**  
  * **Description**: The interval (in ticks) at which the colony ticks to attempt spreading (default: `40`).
* **`.baseColor(int hex)`**  
  * **Description**: Sets the color tint of the colony block.
* **`.energyCapacity(long capacity)`**  
  * **Description**: Sets the maximum GTCEU energy (EU) capacity of the block (default: `100000`).
* **`.maxInputVoltage(long voltage)`**  
  * **Description**: Sets the maximum input voltage (V) of the block (default: `32` for LV).

### Startup Registration Example
```javascript
StartupEvents.registry('block', event => {
    event.create('my_colony', 'gregarious:colony')
        .spreadsTunnel('kubejs:my_tunnel')
        .maxBlocks(250)
        .tickRate(20)
        .baseColor(0xFF5555)
        .energyCapacity(100000)
        .maxInputVoltage(32)
})
```

---

## 2. Tunnel Blocks (`gregarious:tunnel`)
Tunnel blocks form the pathways of the network. They only spread when they are at the "tips" of a branch, growing outwards in a tree-like winding pattern.

### Startup Builder Methods
These methods are configured under the `StartupEvents.registry('block', ...)` event:
* **`.spreadsTunnel(String blockId)`**  
  * **Description**: Sets the block ID of the tunnel block placed when spreading (usually recursive).
* **`.baseColor(int hex)`**  
  * **Description**: Sets the color tint of the base tunnel.
* **`.bloomColor(int hex)`**  
  * **Description**: Sets the color tint of the flower/bloom.
* **`.bloomChance(Float chance)`**  
  * **Description**: The chance (0.0 to 1.0) that a tunnel block will spawn a bloom when placed (default: `0.25`).
* **`.regrowTicks(Integer ticks)`**  
  * **Description**: The average time (in ticks) it takes for a harvested bloom to regrow (default: `20`).
* **`.tickRate(Integer rate)`**  
  * **Description**: The interval (in ticks) at which the tunnel ticks to attempt spreading (default: `40`).
* **`.neighborLimit(Integer limit)`**  
  * **Description**: The maximum number of neighboring biological blocks allowed around a target block for spreading to succeed. A value of `1` enforces strict tree-like branching (default: `1`).
* **`.branchingChance(Float chance)`**  
  * **Description**: The probability (0.0 to 1.0) that the tip will branch into multiple directions in a single growth tick (default: `0.15`).
* **`.bloomDrop(String itemId, double chance, int minCount, int maxCount)`**  
  * **Description**: Adds a bloom harvest drop with a custom chance and variable quantities between `minCount` and `maxCount`.

### Startup Registration Example
```javascript
StartupEvents.registry('block', event => {
    event.create('my_tunnel', 'gregarious:tunnel')
        .spreadsTunnel('kubejs:my_tunnel')
        .baseColor(0xFF5555)
        .bloomColor(0x55FF55)
        .neighborLimit(1)
        .branchingChance(0.20)
        .bloomChance(0.40)
        .regrowTicks(100)
        .tickRate(40)
        .bloomDrop('minecraft:diamond', 0.1, 1, 2)
})
```

---

## 3. Server-Side Colony Growth Recipes
Colony fueling, inputs (items, fluids, and EU energy), and food blocks are defined server-side using the `gregarious:colony_growth` recipe type. This allows you to reload recipes dynamically using `/reload`.

### Recipe JSON Fields
* **`colony`** (String): Registry ID of the target colony block (e.g., `kubejs:acetobacter_colony`).
* **`input_block`** (String): Registry ID of the block that this colony infects and spreads on (e.g., `kubejs:agar` or `minecraft:stone`).
* **`input_item`** (Ingredient, optional): The food item required for growth.
* **`input_fluid`** (FluidStack, optional): The fluid required for growth (contains `fluid` and `amount`).
* **`input_energy`** (Long, optional): The GTCEU energy (EU) required for growth.
* **`fuel_ticks`** (Integer): The amount of fuel ticks granted when resources are consumed.

### Server Recipe Example (`server_scripts`)
```javascript
ServerEvents.recipes(event => {
    // Custom Growth Recipe: Acetobacter
    event.custom({
        type: 'gregarious:colony_growth',
        colony: 'kubejs:acetobacter_colony',
        input_block: 'kubejs:agar',
        input_item: { item: 'minecraft:raw_beef' },
        input_fluid: { fluid: 'minecraft:water', amount: 100 },
        input_energy: 50,
        fuel_ticks: 2000
    })
})
```

---

## 4. Automation and Interaction
* **Item Capability**: Exposes a 1-slot inventory. Only items matching the active recipe's input items can be inserted by pipes, hoppers, or automation.
* **Fluid Capability**: Exposes a 16000 mB fluid tank. Only fluids matching the active recipe's input fluids can be piped in.
* **Energy Capability**: Exposes a GTCEU energy container. Allows receiving power from wires and cables matching the configured voltage and capacity.
* **Right-Click Interaction**: Players can manually right-click the colony block with the recipe's input item to consume 1 item and add fuel immediately.
* **Touch Deactivation**: When networks of different species touch or two different colonies touch, both colonies immediately deactivate (fuel ticks set to 0) to prevent TPS lag.

---

## 5. HUD Display (Jade Overlay)
When looking at a Colony Block in-world, Jade displays:
1. **Status**: Active / Inactive.
2. **Fuel**: Remaining ticks and seconds.
3. **Network Size**: Current blocks in the network / maximum supported size.
4. **Stored Resources**:
   * Items (count and item name).
   * Fluid (fluid name, current mB, and capacity).
   * Energy (stored EU / maximum EU capacity).
5. **Growth Requirements**:
   * Expected input item, fluid, and energy inputs.
   * Fuel ticks yield upon consumption.
