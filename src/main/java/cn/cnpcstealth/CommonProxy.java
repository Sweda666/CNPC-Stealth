package cn.cnpcstealth;

import cn.cnpcstealth.network.StatePacket;
import cn.cnpcstealth.network.RuntimePacket;

public class CommonProxy {
    public void preInit() { }
    public void receiveState(StatePacket packet) { }
    public void receiveRuntime(RuntimePacket packet) { }
}
