/*
 * Часть форка EWZ. Лицензия GPL-3.0.
 */

package meteordevelopment.meteorclient.utils.render;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.entity.player.AttackEntityEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.utils.PreInit;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.LivingEntity;

import static meteordevelopment.meteorclient.MeteorClient.mc;

/** Общая «текущая цель» для кольца и карточки цели: кого били или на кого навели прицел. */
public final class VisualTarget {
    private static final long KEEP_MS = 3000;

    private static LivingEntity target;
    private static long until;

    private VisualTarget() {
    }

    @PreInit
    public static void init() {
        MeteorClient.EVENT_BUS.subscribe(VisualTarget.class);
    }

    public static LivingEntity get() {
        if (target == null || mc.world == null) return null;
        if (System.currentTimeMillis() > until || target.isRemoved() || !target.isAlive() || target.getEntityWorld() != mc.world) target = null;
        return target;
    }

    private static void set(LivingEntity entity) {
        target = entity;
        until = System.currentTimeMillis() + KEEP_MS;
    }

    @EventHandler
    private static void onAttack(AttackEntityEvent event) {
        if (event.entity instanceof LivingEntity living) set(living);
    }

    @EventHandler
    private static void onTick(TickEvent.Post event) {
        if (mc.targetedEntity instanceof LivingEntity living) set(living);
    }
}
