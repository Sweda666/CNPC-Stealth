package cn.cnpcstealth.network;

import cn.cnpcstealth.config.StealthSettings;

/** Keep unchanged NPCs quiet, while phase changes bypass the normal five-tick interval. */
public final class StateSync {
    public enum Delivery { NONE, FULL, RUNTIME }
    private StealthSettings settings;
    private RuntimePacket runtime;
    private int fullTick;

    public Delivery next(int tick, StealthSettings currentSettings, RuntimePacket current, boolean force) {
        if (settings != currentSettings || tick - fullTick >= 200 || tick < fullTick) {
            settings = currentSettings; runtime = current; fullTick = tick;
            return Delivery.FULL;
        }
        if ((force || tick % 5 == 0 || !current.samePhase(runtime)) && (force || !current.sameState(runtime))) {
            runtime = current;
            return Delivery.RUNTIME;
        }
        return Delivery.NONE;
    }
}
