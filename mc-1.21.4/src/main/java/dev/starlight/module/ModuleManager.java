package dev.starlight.module;

import dev.starlight.hud.*;
import dev.starlight.module.impl.*;
import java.util.List;

public class ModuleManager {
    public static final List<Module> MODULES = List.of(
        new SimpleModule("Cooldowns", Category.COMBAT),
        new SimpleModule("Hit Sounds", Category.COMBAT),
        new SimpleModule("Item Highlighter", Category.COMBAT),

        new SimpleModule("Auto Sprint", Category.MOVEMENT),
        new SimpleModule("Jump Circle", Category.MOVEMENT),

        new SimpleModule("Aspect Ratio", Category.VISUALS),
        new SimpleModule("Custom Fog", Category.VISUALS),
        new SimpleModule("Free Look", Category.VISUALS),
        new HitBubblesModule(),
        new ParticlesModule(),
        new TargetEspModule(),
        new FriendsModule(),
        new SimpleModule("Item Physics", Category.VISUALS),
        new RoundedUiModule(),
        new AccentModule(),
        new HandsModule(),
        new InfoBarElement(),
        new FpsPingElement(),
        new CoordsElement(),
        new CpsElement(),
        new KeystrokesElement(),
        new ArmorElement(),
        new EffectsElement(),
        new TotemsElement(),

        new SimpleModule("Auto Respawn", Category.PLAYER),
        new SimpleModule("Fast Exp", Category.PLAYER),
        new SimpleModule("Middle Click", Category.PLAYER),

        new SimpleModule("Chat Helper", Category.OTHER),
        new SimpleModule("Death Coords", Category.OTHER),
        new SimpleModule("Name Protect", Category.OTHER),
        new SimpleModule("Sounds", Category.OTHER)
    );
}
