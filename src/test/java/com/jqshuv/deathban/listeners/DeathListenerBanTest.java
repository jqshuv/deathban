package com.jqshuv.deathban.listeners;

import org.bukkit.BanList;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DeathListenerBanTest {

    @Test
    void ipBanAlsoAddsPlayerNameBan() {
        List<String> nameBans = new ArrayList<>();
        List<String> ipBans = new ArrayList<>();

        DeathListener.addBanEntries(recordingBanList(nameBans), recordingBanList(ipBans),
                "Jqshuv", "192.0.2.10", "Death ban", new Date(1_000), true);

        assertEquals(List.of("Jqshuv"), nameBans);
        assertEquals(List.of("192.0.2.10"), ipBans);
    }

    @Test
    void disabledIpBanAddsOnlyPlayerNameBan() {
        List<String> nameBans = new ArrayList<>();

        DeathListener.addBanEntries(recordingBanList(nameBans), null,
                "Jqshuv", null, "Death ban", new Date(1_000), false);

        assertEquals(List.of("Jqshuv"), nameBans);
    }

    private BanList recordingBanList(List<String> targets) {
        return (BanList) Proxy.newProxyInstance(BanList.class.getClassLoader(), new Class<?>[]{BanList.class},
                (proxy, method, arguments) -> {
                    if (method.getName().equals("addBan")) {
                        targets.add((String) arguments[0]);
                    }
                    return null;
                });
    }
}