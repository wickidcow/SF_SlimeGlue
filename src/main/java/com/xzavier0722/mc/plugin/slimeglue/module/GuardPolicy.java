package com.xzavier0722.mc.plugin.slimeglue.module;

final class GuardPolicy {
    private GuardPolicy() {}

    static int partnerX(boolean left, int facingZ) { return left ? -facingZ : facingZ; }
    static int partnerZ(boolean left, int facingX) { return left ? facingX : -facingX; }
}
