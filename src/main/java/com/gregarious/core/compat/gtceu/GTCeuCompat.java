package com.gregarious.core.compat.gtceu;

import com.gregtechceu.gtceu.api.capability.IEnergyContainer;
import com.gregtechceu.gtceu.api.capability.forge.GTCapability;
import net.minecraft.core.Direction;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;

import java.util.function.LongSupplier;
import java.util.function.LongConsumer;

public class GTCeuCompat {
    public static Capability<?> getEnergyCapability() {
        return GTCapability.CAPABILITY_ENERGY_CONTAINER;
    }

    public static LazyOptional<?> createEnergyContainer(long maxCapacity,
                                                        long maxInputVoltage,
                                                        LongSupplier energyGetter,
                                                        LongConsumer energySetter,
                                                        Runnable onDirty) {
        IEnergyContainer container = new IEnergyContainer() {
            @Override
            public long acceptEnergyFromNetwork(Direction side, long voltage, long amperage) {
                if (voltage > maxInputVoltage) {
                    return 0;
                }
                long stored = energyGetter.getAsLong();
                long space = maxCapacity - stored;
                if (space <= 0) return 0;

                long toAccept = Math.min(space, voltage * amperage);
                energySetter.accept(stored + toAccept);
                onDirty.run();

                long consumedAmperage = (toAccept + voltage - 1) / voltage;
                return consumedAmperage;
            }

            @Override
            public boolean inputsEnergy(Direction side) {
                return true;
            }

            @Override
            public boolean outputsEnergy(Direction side) {
                return false;
            }

            @Override
            public long changeEnergy(long differenceAmount) {
                long stored = energyGetter.getAsLong();
                long newEnergy = Math.max(0, Math.min(maxCapacity, stored + differenceAmount));
                energySetter.accept(newEnergy);
                onDirty.run();
                return newEnergy - stored;
            }

            @Override
            public long getEnergyStored() {
                return energyGetter.getAsLong();
            }

            @Override
            public long getEnergyCapacity() {
                return maxCapacity;
            }

            @Override
            public long getInputAmperage() {
                return 2;
            }

            @Override
            public long getInputVoltage() {
                return maxInputVoltage;
            }
        };
        return LazyOptional.of(() -> container);
    }
}
