package me.pixily.antiquity;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.List;
import java.util.UUID;

public class AntiquityPlugin extends JavaPlugin implements Listener, CommandExecutor {

    private NamespacedKey weaponTypeKey;
    private NamespacedKey tntOwnerKey;
    private TeamEventManager teamManager;

    @Override
    public void onEnable() {
        weaponTypeKey = new NamespacedKey(this, "versesmp_type");
        tntOwnerKey = new NamespacedKey(this, "versesmp_tnt_owner");

        getServer().getPluginManager().registerEvents(this, this);
        registerCmd("antiquity");
        registerCmd("godantiquity");
        registerCmd("flail");
        registerCmd("superflail");

        this.teamManager = new TeamEventManager(this);
        getServer().getPluginManager().registerEvents(teamManager, this);
        if (getCommand("team") != null) {
            getCommand("team").setExecutor(teamManager);
        }
        if (getCommand("tc") != null) {
            getCommand("tc").setExecutor(teamManager);
        }

        getLogger().info("Verse SMP plugin je pokrenut!");
    }

    private void registerCmd(String name) {
        if (getCommand(name) != null) {
            getCommand(name).setExecutor(this);
        }
    }

    private Attribute resolveAttribute(String modernName, String legacyName) {
        try {
            return Attribute.valueOf(modernName);
        } catch (IllegalArgumentException ignored) {
            return Attribute.valueOf(legacyName);
        }
    }

    private Sound resolveWindSound() {
        for (String name : List.of("ENTITY_WIND_CHARGE_BURST", "ENTITY_BREEZE_WIND_BURST", "ENTITY_GENERIC_EXPLODE")) {
            try {
                return Sound.valueOf(name);
            } catch (IllegalArgumentException ignored) {
            }
        }
        return Sound.ENTITY_PLAYER_ATTACK_STRONG;
    }

    public ItemStack createAntiquity(boolean isGod) {
        ItemStack spear = new ItemStack(Material.TRIDENT);
        ItemMeta meta = spear.getItemMeta();
        if (meta != null) {
            if (isGod) {
                meta.displayName(Component.text("GOD ANTIQUITY", NamedTextColor.RED)
                        .decoration(TextDecoration.BOLD, true)
                        .decoration(TextDecoration.ITALIC, false));

                meta.lore(List.of(
                        Component.text("• God Spear (Napredna verzija)", NamedTextColor.DARK_RED)
                                .decoration(TextDecoration.ITALIC, false),
                        Component.text("• 20 srca (40 HP) damage jednim udarcem", NamedTextColor.RED)
                                .decoration(TextDecoration.ITALIC, false),
                        Component.text("• +20 HP (10 srca) armora/healtha", NamedTextColor.GOLD)
                                .decoration(TextDecoration.ITALIC, false),
                        Component.text("• Bez cooldown-a na hitu", NamedTextColor.YELLOW)
                                .decoration(TextDecoration.ITALIC, false),
                        Component.text("• Desni klik: baca smrtonosni TNT", NamedTextColor.LIGHT_PURPLE)
                                .decoration(TextDecoration.ITALIC, false)
                ));
            } else {
                meta.displayName(Component.text("ANTIQUITY", NamedTextColor.GOLD)
                        .decoration(TextDecoration.BOLD, true)
                        .decoration(TextDecoration.ITALIC, false));

                meta.lore(List.of(
                        Component.text("• God Spear", NamedTextColor.YELLOW)
                                .decoration(TextDecoration.ITALIC, false),
                        Component.text("• 10 srca (20 HP) damage jednim udarcem", NamedTextColor.RED)
                                .decoration(TextDecoration.ITALIC, false),
                        Component.text("• Bez cooldown-a na hitu", NamedTextColor.YELLOW)
                                .decoration(TextDecoration.ITALIC, false),
                        Component.text("• Desni klik: baca smrtonosni TNT", NamedTextColor.LIGHT_PURPLE)
                                .decoration(TextDecoration.ITALIC, false)
                ));
            }

            meta.setUnbreakable(true);
            meta.addItemFlags(ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);

            Attribute attackSpeedAttr = resolveAttribute("ATTACK_SPEED", "GENERIC_ATTACK_SPEED");
            AttributeModifier noCooldown = new AttributeModifier(
                    new NamespacedKey(this, isGod ? "god_antiquity_speed" : "antiquity_speed"),
                    100.0,
                    AttributeModifier.Operation.ADD_NUMBER,
                    EquipmentSlotGroup.MAINHAND
            );
            meta.addAttributeModifier(attackSpeedAttr, noCooldown);

            if (isGod) {
                Attribute maxHealthAttr = resolveAttribute("MAX_HEALTH", "GENERIC_MAX_HEALTH");
                Attribute armorAttr = resolveAttribute("ARMOR", "GENERIC_ARMOR");

                AttributeModifier extraHealth = new AttributeModifier(
                        new NamespacedKey(this, "god_antiquity_health"),
                        20.0,
                        AttributeModifier.Operation.ADD_NUMBER,
                        EquipmentSlotGroup.MAINHAND
                );
                meta.addAttributeModifier(maxHealthAttr, extraHealth);

                AttributeModifier extraArmor = new AttributeModifier(
                        new NamespacedKey(this, "god_antiquity_armor"),
                        20.0,
                        AttributeModifier.Operation.ADD_NUMBER,
                        EquipmentSlotGroup.MAINHAND
                );
                meta.addAttributeModifier(armorAttr, extraArmor);
            }

            meta.getPersistentDataContainer().set(
                    weaponTypeKey,
                    PersistentDataType.STRING,
                    isGod ? "GOD" : "NORMAL"
            );
            spear.setItemMeta(meta);
        }
        return spear;
    }

    public ItemStack createFlail(boolean isSuper) {
        ItemStack flail = new ItemStack(Material.MACE);
        ItemMeta meta = flail.getItemMeta();
        if (meta != null) {
            if (isSuper) {
                meta.displayName(Component.text("SUPER FLAIL", NamedTextColor.LIGHT_PURPLE)
                        .decoration(TextDecoration.BOLD, true)
                        .decoration(TextDecoration.ITALIC, false));

                meta.lore(List.of(
                        Component.text("• Duplo jaci od Flail-a", NamedTextColor.DARK_PURPLE)
                                .decoration(TextDecoration.ITALIC, false),
                        Component.text("• Desni klik: 10 srca (ignorise armor)", NamedTextColor.RED)
                                .decoration(TextDecoration.ITALIC, false)
                ));
            } else {
                meta.displayName(Component.text("FLAIL", NamedTextColor.AQUA)
                        .decoration(TextDecoration.BOLD, true)
                        .decoration(TextDecoration.ITALIC, false));

                meta.lore(List.of(
                        Component.text("• Mace sa brzinom maca (Sword cooldown)", NamedTextColor.GRAY)
                                .decoration(TextDecoration.ITALIC, false),
                        Component.text("• Radi kao Sword u borbi", NamedTextColor.WHITE)
                                .decoration(TextDecoration.ITALIC, false)
                ));
            }

            meta.setUnbreakable(true);
            meta.addItemFlags(
                    ItemFlag.HIDE_UNBREAKABLE,
                    ItemFlag.HIDE_ATTRIBUTES,
                    ItemFlag.HIDE_ENCHANTS
            );

            Attribute attackSpeedAttr = resolveAttribute("ATTACK_SPEED", "GENERIC_ATTACK_SPEED");
            Attribute attackDamageAttr = resolveAttribute("ATTACK_DAMAGE", "GENERIC_ATTACK_DAMAGE");

            AttributeModifier swordSpeed = new AttributeModifier(
                    new NamespacedKey(this, isSuper ? "super_flail_speed" : "flail_sword_speed"),
                    1.0,
                    AttributeModifier.Operation.ADD_NUMBER,
                    EquipmentSlotGroup.MAINHAND
            );
            meta.addAttributeModifier(attackSpeedAttr, swordSpeed);

            AttributeModifier swordDamage = new AttributeModifier(
                    new NamespacedKey(this, isSuper ? "super_flail_damage" : "flail_sword_damage"),
                    isSuper ? 6.0 : 2.0,
                    AttributeModifier.Operation.ADD_NUMBER,
                    EquipmentSlotGroup.MAINHAND
            );
            meta.addAttributeModifier(attackDamageAttr, swordDamage);

            meta.getPersistentDataContainer().set(
                    weaponTypeKey,
                    PersistentDataType.STRING,
                    isSuper ? "SUPER_FLAIL" : "FLAIL"
            );
            flail.setItemMeta(meta);
        }
        return flail;
    }

    private String getWeaponType(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return null;
        return item.getItemMeta().getPersistentDataContainer().get(weaponTypeKey, PersistentDataType.STRING);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String cmdName = command.getName().toLowerCase();
        Player target = null;

        if (args.length == 0 && sender instanceof Player p) {
            target = p;
        } else if (args.length >= 2 && args[0].equalsIgnoreCase("give")) {
            target = Bukkit.getPlayerExact(args[1]);
        }

        if (target == null) {
            sender.sendMessage(Component.text("Upotreba: /" + cmdName + " [give <igrac>]", NamedTextColor.RED));
            return true;
        }

        switch (cmdName) {
            case "flail" -> {
                target.getInventory().addItem(createFlail(false));
                target.sendMessage(Component.text("Dobio si ", NamedTextColor.GRAY)
                        .append(Component.text("FLAIL", NamedTextColor.AQUA, TextDecoration.BOLD)));
            }
            case "superflail" -> {
                target.getInventory().addItem(createFlail(true));
                target.sendMessage(Component.text("Dobio si ", NamedTextColor.GRAY)
                        .append(Component.text("SUPER FLAIL", NamedTextColor.LIGHT_PURPLE, TextDecoration.BOLD)));
            }
            case "godantiquity" -> {
                target.getInventory().addItem(createAntiquity(true));
                target.sendMessage(Component.text("Dobio si ", NamedTextColor.GRAY)
                        .append(Component.text("GOD ANTIQUITY", NamedTextColor.RED, TextDecoration.BOLD)));
            }
            default -> {
                target.getInventory().addItem(createAntiquity(false));
                target.sendMessage(Component.text("Dobio si ", NamedTextColor.GRAY)
                        .append(Component.text("ANTIQUITY", NamedTextColor.GOLD, TextDecoration.BOLD)));
            }
        }
        return true;
    }

    @EventHandler
    public void onHit(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player attacker)) return;
        String type = getWeaponType(attacker.getInventory().getItemInMainHand());
        if (type == null) return;
        if (!(event.getEntity() instanceof LivingEntity victim)) return;

        if (type.equals("FLAIL") || type.equals("SUPER_FLAIL")) {
            boolean isSuper = type.equals("SUPER_FLAIL");
            double mult = isSuper ? 2.0 : 1.0;

            double fallBonus = attacker.getFallDistance() > 1.0 ? attacker.getFallDistance() * 4.0 * mult : 0.0;
            event.setDamage((event.getDamage() * mult) + fallBonus);

            Vector push = victim.getLocation().toVector()
                    .subtract(attacker.getLocation().toVector())
                    .normalize()
                    .multiply(1.4 * mult);
            push.setY(0.95 * mult);
            victim.setVelocity(push);

            attacker.setFallDistance(0f);
            attacker.setVelocity(attacker.getVelocity().setY(0.85 * mult));

            victim.getWorld().spawnParticle(Particle.CLOUD, victim.getLocation().add(0, 1, 0), isSuper ? 36 : 18, 0.5, 0.35, 0.5, 0.1);
            victim.getWorld().playSound(victim.getLocation(), resolveWindSound(), 1.0f, isSuper ? 0.75f : 1.0f);
            return;
        }

        double damage = type.equals("GOD") ? 40.0 : 20.0;
        event.setDamage(damage);

        Bukkit.getScheduler().runTask(this, () -> victim.setNoDamageTicks(0));
    }

    @EventHandler
    public void onRightClick(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Player player = event.getPlayer();
        String type = getWeaponType(player.getInventory().getItemInMainHand());
        if (type == null || type.equals("FLAIL")) return;

        if (type.equals("SUPER_FLAIL")) {
            event.setCancelled(true);
            Location center = player.getLocation();
            center.getWorld().spawnParticle(Particle.SONIC_BOOM, center.add(0, 1, 0), 12, 1.5, 0.5, 1.5, 0);
            center.getWorld().playSound(center, Sound.ENTITY_WARDEN_SONIC_BOOM, 1.2f, 1.1f);

            for (Entity entity : player.getNearbyEntities(5.0, 5.0, 5.0)) {
                if (entity instanceof LivingEntity target && !entity.getUniqueId().equals(player.getUniqueId())) {
                    double newHealth = Math.max(0.0, target.getHealth() - 20.0);
                    target.setHealth(newHealth);
                }
            }
            return;
        }

        event.setCancelled(true);

        Location spawnLoc = player.getEyeLocation().add(player.getLocation().getDirection().multiply(1.2));
        TNTPrimed tnt = player.getWorld().spawn(spawnLoc, TNTPrimed.class);
        tnt.setVelocity(player.getLocation().getDirection().multiply(1.8));
        tnt.setFuseTicks(60);
        tnt.setSource(player);
        tnt.getPersistentDataContainer().set(tntOwnerKey, PersistentDataType.STRING, player.getUniqueId().toString());

        player.playSound(player.getLocation(), Sound.ENTITY_TNT_PRIMED, 1.0f, 1.2f);

        new BukkitRunnable() {
            @Override
            public void run() {
                if (!tnt.isValid() || tnt.isDead()) {
                    cancel();
                    return;
                }

                String ownerStr = tnt.getPersistentDataContainer().get(tntOwnerKey, PersistentDataType.STRING);
                UUID ownerId = ownerStr != null ? UUID.fromString(ownerStr) : null;

                for (Entity nearby : tnt.getNearbyEntities(1.3, 1.3, 1.3)) {
                    if (nearby instanceof Player target) {
                        if (ownerId != null && target.getUniqueId().equals(ownerId)) continue;

                        target.getWorld().createExplosion(target.getLocation(), 2.0f, false, false, tnt);
                        target.setHealth(0.0);
                        tnt.remove();
                        cancel();
                        return;
                    }
                }
            }
        }.runTaskTimer(this, 1L, 1L);
    }

    @EventHandler
    public void onExplode(EntityExplodeEvent event) {
        if (event.getEntity().getPersistentDataContainer().has(tntOwnerKey, PersistentDataType.STRING)) {
            event.blockList().clear();
        }
    }
}
