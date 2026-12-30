package com.nathan.staffelement;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class StaffElementPlugin extends JavaPlugin implements Listener {
    private NamespacedKey kindKey, ownerKey, elementKey, levelKey, xpKey;
    private final Map<UUID, Long> lastClick = new HashMap<>();
    private final Map<UUID, ItemStack> respawnStaff = new HashMap<>();
    private static final String GUI_TITLE = "Staff Element | Elements & Crafting";
    private static final String[] ELEMENTS = {"Fire", "Water", "Air", "Earth"};

    @Override
    public void onEnable() {
        kindKey = new NamespacedKey(this, "kind");
        ownerKey = new NamespacedKey(this, "owner");
        elementKey = new NamespacedKey(this, "element");
        levelKey = new NamespacedKey(this, "level");
        xpKey = new NamespacedKey(this, "xp");
        Bukkit.getPluginManager().registerEvents(this, this);
        registerRecipes();
        getLogger().info("Staff Element enabled. Made by Nathan.");
    }

    private ItemStack createStaff(UUID owner) {
        ItemStack item = new ItemStack(Material.TRIDENT);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text("Mystic Trident", NamedTextColor.AQUA));
        meta.lore(java.util.List.of(Component.text("Soulbound to its owner", NamedTextColor.GRAY),
                Component.text("Right-click: Primary ability", NamedTextColor.YELLOW),
                Component.text("Sneak + right-click: Secondary ability", NamedTextColor.YELLOW),
                Component.text("Double right-click: Ultimate", NamedTextColor.LIGHT_PURPLE),
                Component.text("Use /elements for the guide", NamedTextColor.GRAY)));
        meta.getPersistentDataContainer().set(kindKey, PersistentDataType.STRING, "staff");
        meta.getPersistentDataContainer().set(ownerKey, PersistentDataType.STRING, owner.toString());
        meta.getPersistentDataContainer().set(levelKey, PersistentDataType.INTEGER, 1);
        meta.getPersistentDataContainer().set(xpKey, PersistentDataType.INTEGER, 0);
        item.setItemMeta(meta);
        return item;
    }

    private boolean isStaff(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        return "staff".equals(item.getItemMeta().getPersistentDataContainer().get(kindKey, PersistentDataType.STRING));
    }

    private boolean isOwnedBy(ItemStack item, Player player) {
        if (!isStaff(item)) return true;
        String owner = item.getItemMeta().getPersistentDataContainer().get(ownerKey, PersistentDataType.STRING);
        return player.getUniqueId().toString().equals(owner);
    }

    private String element(ItemStack item) {
        return item.getItemMeta().getPersistentDataContainer().get(elementKey, PersistentDataType.STRING);
    }

    private int level(ItemStack item) {
        Integer value = item.getItemMeta().getPersistentDataContainer().get(levelKey, PersistentDataType.INTEGER);
        return value == null ? 1 : value;
    }

    private void updateStaff(ItemStack item, String element, int level, int xp) {
        ItemMeta meta = item.getItemMeta();
        var pdc = meta.getPersistentDataContainer();
        if (element == null) pdc.remove(elementKey); else pdc.set(elementKey, PersistentDataType.STRING, element);
        pdc.set(levelKey, PersistentDataType.INTEGER, level);
        pdc.set(xpKey, PersistentDataType.INTEGER, xp);
        String name = element == null ? "Mystic Trident" : element + " Mystic Trident";
        NamedTextColor color = switch (element == null ? "none" : element) {
            case "Fire" -> NamedTextColor.RED;
            case "Water" -> NamedTextColor.BLUE;
            case "Air" -> NamedTextColor.WHITE;
            case "Earth" -> NamedTextColor.GREEN;
            default -> NamedTextColor.AQUA;
        };
        meta.displayName(Component.text(name + (element == null ? "" : " | Level " + level), color));
        meta.lore(java.util.List.of(
                Component.text("Soulbound to its owner", NamedTextColor.GRAY),
                Component.text(element == null ? "No element attached" : "Element: " + element, NamedTextColor.YELLOW),
                Component.text("Level: " + level + " | XP: " + xp + "/100", NamedTextColor.AQUA),
                Component.text("Right-click: Primary | Sneak + right-click: Secondary", NamedTextColor.GRAY),
                Component.text("Double right-click: Ultimate", NamedTextColor.LIGHT_PURPLE),
                Component.text("Use /elements for recipes and repairs", NamedTextColor.GRAY)));
        item.setItemMeta(meta);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        boolean found = false;
        for (ItemStack item : player.getInventory().getContents()) if (isStaff(item) && isOwnedBy(item, player)) found = true;
        if (!found) player.getInventory().addItem(createStaff(player.getUniqueId()));
    }

    @EventHandler
    public void onSoulboundPickup(EntityPickupItemEvent event) {
        if (event.getEntity() instanceof Player player && isStaff(event.getItem().getItemStack())
                && !isOwnedBy(event.getItem().getItemStack(), player)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (event.getWhoClicked() instanceof Player player && isStaff(event.getCurrentItem()) && !isOwnedBy(event.getCurrentItem(), player)) {
            event.setCancelled(true);
            player.sendMessage(Component.text("This Mystic Trident belongs to another player.", NamedTextColor.RED));
        }
        if (event.getView().getTitle().equals(GUI_TITLE)) {
            event.setCancelled(true);
            if (!(event.getWhoClicked() instanceof Player player)) return;
            int slot = event.getRawSlot();
            if (slot >= 10 && slot <= 13) showElement(player, ELEMENTS[slot - 10]);
            else if (slot == 31) player.closeInventory();
        } else if (event.getView().getTitle().startsWith("Staff Element | ")) {
            event.setCancelled(true);
            if (event.getWhoClicked() instanceof Player player && event.getRawSlot() == 22) openGuide(player);
        }
    }

    private void openGuide(Player player) {
        Inventory inv = Bukkit.createInventory(null, 45, GUI_TITLE);
        inv.setItem(10, menuItem(Material.BLAZE_POWDER, "Fire Element", "Recipe: 4 Mystic Dust + Blaze Rod + Magma Cream", "Boost: Nether and lava"));
        inv.setItem(11, menuItem(Material.HEART_OF_THE_SEA, "Water Element", "Recipe: 4 Mystic Dust + Prismarine Shard + Heart of the Sea", "Boost: Oceans and underwater"));
        inv.setItem(12, menuItem(Material.FEATHER, "Air Element", "Recipe: 4 Mystic Dust + Feather + Phantom Membrane", "Boost: High places and storms"));
        inv.setItem(13, menuItem(Material.MOSS_BLOCK, "Earth Element", "Recipe: 4 Mystic Dust + Moss Block + Amethyst Shard", "Boost: Caves and mountains"));
        inv.setItem(22, menuItem(Material.ANVIL, "Repairs", "Level 2 repair: 4 Mystic Dust + Diamond", "Level 1 repair: 4 Mystic Dust + Iron Ingots", "Repairs only work on a gemmed staff."));
        inv.setItem(31, menuItem(Material.BARRIER, "Close"));
        player.openInventory(inv);
    }

    private void showElement(Player player, String element) {
        Material icon = switch (element) { case "Fire" -> Material.BLAZE_POWDER; case "Water" -> Material.HEART_OF_THE_SEA; case "Air" -> Material.FEATHER; default -> Material.MOSS_BLOCK; };
        Inventory inv = Bukkit.createInventory(null, 27, "Staff Element | " + element);
        inv.setItem(11, menuItem(icon, element + " Gem", "Craft the gem using the recipe in the main guide.", "Hold the gem in your main hand and your Mystic Trident in your offhand", "to attach it."));
        inv.setItem(13, menuItem(Material.NETHER_STAR, "Three abilities", "Right-click: Primary", "Sneak + right-click: Secondary", "Double right-click: Ultimate"));
        inv.setItem(15, menuItem(Material.EXPERIENCE_BOTTLE, "Levels", "Gain XP by using elemental abilities and defeating mobs.", "100 XP upgrades Level 1 to 2, then Level 2 to 3."));
        inv.setItem(22, menuItem(Material.ARROW, "Back to elements"));
        player.openInventory(inv);
    }

    private ItemStack menuItem(Material material, String name, String... lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(name, NamedTextColor.GOLD));
        meta.lore(java.util.Arrays.stream(lore).map(line -> Component.text(line, NamedTextColor.GRAY)).toList());
        item.setItemMeta(meta);
        return item;
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        ItemStack hand = event.getItem();
        if (hand == null) return;
        if (isStaff(hand) && !isOwnedBy(hand, player)) {
            event.setCancelled(true);
            player.sendMessage(Component.text("This Mystic Trident belongs to another player.", NamedTextColor.RED));
            return;
        }
        if (isRepair(hand) && isStaff(player.getInventory().getItemInOffHand())) {
            ItemStack repairStaff = player.getInventory().getItemInOffHand();
            String repairType = hand.getItemMeta().getPersistentDataContainer().get(elementKey, PersistentDataType.STRING);
            int currentLevel = level(repairStaff);
            if (element(repairStaff) == null) {
                player.sendMessage(Component.text("You cannot repair a trident without an elemental gem.", NamedTextColor.RED));
                return;
            }
            if ("level2_repair".equals(repairType) && currentLevel == 2) {
                updateStaff(repairStaff, element(repairStaff), 3, 0);
            } else if ("level1_repair".equals(repairType) && currentLevel == 1) {
                updateStaff(repairStaff, element(repairStaff), 2, 0);
            } else {
                player.sendMessage(Component.text("That repair item does not match your staff's current level.", NamedTextColor.RED));
                return;
            }
            hand.setAmount(hand.getAmount() - 1);
            player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_USE, 1, 1.2f);
            player.sendMessage(Component.text("Your elemental gem has been repaired!", NamedTextColor.GREEN));
            return;
        }
        if (isGem(hand) && isStaff(player.getInventory().getItemInOffHand())) {
            ItemStack staff = player.getInventory().getItemInOffHand();
            if (!isOwnedBy(staff, player)) return;
            if (element(staff) != null) {
                player.sendMessage(Component.text("Your trident already has an element attached.", NamedTextColor.RED));
                return;
            }
            String gemElement = hand.getItemMeta().getPersistentDataContainer().get(elementKey, PersistentDataType.STRING);
            updateStaff(staff, gemElement, 1, 0);
            hand.setAmount(hand.getAmount() - 1);
            player.getWorld().spawnParticle(Particle.END_ROD, player.getLocation().add(0, 1, 0), 35, .5, .7, .5, .03);
            player.playSound(player.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 1, 1.4f);
            player.sendMessage(Component.text(gemElement + " has been attached to your Mystic Trident!", NamedTextColor.GREEN));
            return;
        }
        if (!isStaff(hand) || (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK)) return;
        String currentElement = element(hand);
        if (currentElement == null) { player.sendMessage(Component.text("Attach an elemental gem first. Hold the gem and keep your trident in your offhand.", NamedTextColor.YELLOW)); return; }
        long now = System.currentTimeMillis();
        long previous = lastClick.getOrDefault(player.getUniqueId(), 0L);
        boolean ultimate = now - previous < 450;
        lastClick.put(player.getUniqueId(), now);
        if (player.isSneaking()) useAbility(player, hand, currentElement, 2);
        else if (ultimate) useAbility(player, hand, currentElement, 3);
        else useAbility(player, hand, currentElement, 1);
    }

    private boolean isRepair(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        return "repair".equals(item.getItemMeta().getPersistentDataContainer().get(kindKey, PersistentDataType.STRING));
    }

    private boolean isGem(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        return "gem".equals(item.getItemMeta().getPersistentDataContainer().get(kindKey, PersistentDataType.STRING));
    }

    private void useAbility(Player player, ItemStack staff, String element, int ability) {
        int lvl = level(staff);
        double boost = lvl == 3 ? 1.5 : lvl == 2 ? 1.25 : 1.0;
        World world = player.getWorld();
        boolean empowered = switch (element) {
            case "Fire" -> world.getEnvironment() == World.Environment.NETHER || player.getLocation().getBlock().getType() == Material.LAVA;
            case "Water" -> player.getLocation().getBlock().isLiquid() || player.getLocation().getBlock().getBiome().name().contains("OCEAN") || player.getLocation().getBlock().getBiome().name().contains("RIVER");
            case "Air" -> player.getLocation().getY() > 100 || world.isThundering();
            case "Earth" -> player.getLocation().getY() < 50 || player.getLocation().getBlock().getBiome().name().contains("MOUNTAIN");
            default -> false;
        };
        if (empowered) boost += .35;
        switch (element) {
            case "Fire" -> {
                world.spawnParticle(Particle.FLAME, player.getLocation().add(0, 1, 0), 45, 1, 1, 1, .04);
                if (ability == 1) damageNearby(player, 4 * boost, 3, true);
                else if (ability == 2) { player.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 20 * 8, 0)); damageNearby(player, 2 * boost, 5, true); }
                else damageNearby(player, 8 * boost, 6, true);
            }
            case "Water" -> {
                world.spawnParticle(Particle.SPLASH, player.getLocation().add(0, 1, 0), 55, 1.5, 1, 1.5, .2);
                if (ability == 1) { player.addPotionEffect(new PotionEffect(PotionEffectType.DOLPHINS_GRACE, 20 * 8, 0)); damageNearby(player, 3 * boost, 4, false); }
                else if (ability == 2) { player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 20 * 5, 0)); player.addPotionEffect(new PotionEffect(PotionEffectType.WATER_BREATHING, 20 * 15, 0)); }
                else { damageNearby(player, 7 * boost, 6, false); player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 20 * 8, 1)); }
            }
            case "Air" -> {
                world.spawnParticle(Particle.CLOUD, player.getLocation().add(0, 1, 0), 50, 1.5, 1, 1.5, .12);
                if (ability == 1) { player.setVelocity(player.getLocation().getDirection().multiply(1.5)); damageNearby(player, 2 * boost, 4, false); }
                else if (ability == 2) { player.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 20 * 8, 0)); player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 20 * 8, 1)); }
                else { damageNearby(player, 6 * boost, 7, false); for (Entity e : player.getNearbyEntities(7, 5, 7)) if (e instanceof LivingEntity living && e != player) living.setVelocity(living.getLocation().toVector().subtract(player.getLocation().toVector()).normalize().multiply(1.5).setY(.8)); }
            }
            case "Earth" -> {
                world.spawnParticle(Particle.BLOCK, player.getLocation().add(0, 1, 0), 45, 1, .5, 1, Material.STONE.createBlockData());
                if (ability == 1) { damageNearby(player, 4 * boost, 4, false); player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 20 * 5, 0)); }
                else if (ability == 2) { player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 20 * 10, 1)); player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 20 * 4, 0)); }
                else { damageNearby(player, 8 * boost, 6, false); player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 20 * 8, 1)); }
            }
        }
        addXp(staff, 10);
        player.playSound(player.getLocation(), Sound.ENTITY_ILLUSIONER_CAST_SPELL, 1, 1.1f);
        player.sendMessage(Component.text(element + " ability " + ability + (empowered ? " (environment boosted!)" : "") + " activated.", NamedTextColor.AQUA));
    }

    private void damageNearby(Player player, double damage, double radius, boolean ignite) {
        for (Entity entity : player.getNearbyEntities(radius, radius, radius)) {
            if (entity instanceof LivingEntity living && entity != player) {
                living.damage(damage, player);
                if (ignite) living.setFireTicks(60);
            }
        }
    }

    private void addXp(ItemStack staff, int amount) {
        ItemMeta meta = staff.getItemMeta();
        var pdc = meta.getPersistentDataContainer();
        int lvl = level(staff);
        int xp = pdc.getOrDefault(xpKey, PersistentDataType.INTEGER, 0) + amount;
        if (xp >= 100 && lvl < 3) { lvl++; xp -= 100; }
        pdc.set(levelKey, PersistentDataType.INTEGER, lvl);
        pdc.set(xpKey, PersistentDataType.INTEGER, xp);
        staff.setItemMeta(meta);
        updateStaff(staff, element(staff), lvl, xp);
    }

    @EventHandler
    public void onMobDeath(EntityDeathEvent event) {
        if (event.getEntity().getKiller() == null) return;
        Player killer = event.getEntity().getKiller();
        for (ItemStack item : killer.getInventory().getContents()) if (isStaff(item) && isOwnedBy(item, killer) && element(item) != null) addXp(item, 5);
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        ItemStack staff = null;
        for (ItemStack item : player.getInventory().getContents()) {
            if (isStaff(item) && isOwnedBy(item, player)) { staff = item.clone(); break; }
        }
        ItemStack offhand = player.getInventory().getItemInOffHand();
        if (staff == null && isStaff(offhand) && isOwnedBy(offhand, player)) staff = offhand.clone();
        if (staff == null) return;
        event.getDrops().removeIf(this::isStaff);
        int lvl = level(staff);
        String element = element(staff);
        if (element != null) {
            if (lvl > 1) {
                updateStaff(staff, element, lvl - 1, 0);
                player.sendMessage(Component.text("Your " + element + " gem cracked! Staff level dropped to " + (lvl - 1) + ".", NamedTextColor.RED));
            } else {
                updateStaff(staff, null, 1, 0);
                player.sendMessage(Component.text("Your elemental gem shattered. Your trident is now unpowered.", NamedTextColor.RED));
            }
        }
        for (int i = 0; i < player.getInventory().getSize(); i++) if (isStaff(player.getInventory().getItem(i))) player.getInventory().setItem(i, null);
        if (isStaff(player.getInventory().getItemInOffHand())) player.getInventory().setItemInOffHand(null);
        respawnStaff.put(player.getUniqueId(), staff);
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        ItemStack staff = respawnStaff.remove(event.getPlayer().getUniqueId());
        if (staff != null) Bukkit.getScheduler().runTask(this, () -> event.getPlayer().getInventory().addItem(staff));
    }

    private void registerRecipes() {
        registerGem("Fire", Material.BLAZE_POWDER, Material.BLAZE_ROD, Material.MAGMA_CREAM);
        registerGem("Water", Material.HEART_OF_THE_SEA, Material.PRISMARINE_SHARD, Material.NAUTILUS_SHELL);
        registerGem("Air", Material.FEATHER, Material.PHANTOM_MEMBRANE, Material.STRING);
        registerGem("Earth", Material.MOSS_BLOCK, Material.AMETHYST_SHARD, Material.IRON_INGOT);
        ItemStack dust = new ItemStack(Material.GLOWSTONE_DUST);
        ItemMeta dm = dust.getItemMeta(); dm.displayName(Component.text("Mystic Dust", NamedTextColor.LIGHT_PURPLE));
        dm.getPersistentDataContainer().set(kindKey, PersistentDataType.STRING, "dust"); dust.setItemMeta(dm);
        ShapedRecipe dustRecipe = new ShapedRecipe(new NamespacedKey(this, "mystic_dust"), dust);
        dustRecipe.shape("AGA", "GNG", "AGA"); dustRecipe.setIngredient('A', Material.AMETHYST_SHARD); dustRecipe.setIngredient('G', Material.GLOWSTONE_DUST); dustRecipe.setIngredient('N', Material.NETHER_STAR);
        Bukkit.addRecipe(dustRecipe);
        registerRepair("level2_repair", Material.DIAMOND, "Level 2 Gem Repair", Material.DIAMOND);
        registerRepair("level1_repair", Material.IRON_INGOT, "Level 1 Gem Repair", Material.IRON_INGOT);
    }

    private void registerGem(String element, Material icon, Material ingredientA, Material ingredientB) {
        ItemStack gem = new ItemStack(icon);
        ItemMeta meta = gem.getItemMeta();
        meta.displayName(Component.text(element + " Elemental Gem", NamedTextColor.GOLD));
        meta.lore(java.util.List.of(Component.text("Attach to your Mystic Trident", NamedTextColor.GRAY)));
        meta.getPersistentDataContainer().set(kindKey, PersistentDataType.STRING, "gem");
        meta.getPersistentDataContainer().set(elementKey, PersistentDataType.STRING, element);
        gem.setItemMeta(meta);
        ShapedRecipe recipe = new ShapedRecipe(new NamespacedKey(this, element.toLowerCase() + "_gem"), gem);
        recipe.shape("D D", "ABA", "D D");
        ItemStack dust = new ItemStack(Material.GLOWSTONE_DUST);
        ItemMeta dustMeta = dust.getItemMeta();
        dustMeta.displayName(Component.text("Mystic Dust", NamedTextColor.LIGHT_PURPLE));
        dustMeta.getPersistentDataContainer().set(kindKey, PersistentDataType.STRING, "dust");
        dust.setItemMeta(dustMeta);
        recipe.setIngredient('D', new RecipeChoice.ExactChoice(dust));
        recipe.setIngredient('A', ingredientA);
        recipe.setIngredient('B', ingredientB);
        Bukkit.addRecipe(recipe);
    }

    private void registerRepair(String key, Material core, String name, Material ingredient) {
        ItemStack repair = new ItemStack(Material.ANVIL);
        ItemMeta meta = repair.getItemMeta(); meta.displayName(Component.text(name, NamedTextColor.GREEN));
        meta.getPersistentDataContainer().set(kindKey, PersistentDataType.STRING, "repair");
        meta.getPersistentDataContainer().set(elementKey, PersistentDataType.STRING, key);
        repair.setItemMeta(meta);
        ShapedRecipe recipe = new ShapedRecipe(new NamespacedKey(this, key), repair);
        recipe.shape("D D", " C ", "D D");
        ItemStack dust = new ItemStack(Material.GLOWSTONE_DUST);
        ItemMeta dustMeta = dust.getItemMeta(); dustMeta.displayName(Component.text("Mystic Dust", NamedTextColor.LIGHT_PURPLE));
        dustMeta.getPersistentDataContainer().set(kindKey, PersistentDataType.STRING, "dust"); dust.setItemMeta(dustMeta);
        recipe.setIngredient('D', new RecipeChoice.ExactChoice(dust)); recipe.setIngredient('C', core);
        Bukkit.addRecipe(recipe);
    }

    @Override
    public boolean onCommand(org.bukkit.command.CommandSender sender, org.bukkit.command.Command command, String label, String[] args) {
        if (sender instanceof Player player) { openGuide(player); return true; }
        sender.sendMessage("This command can only be used in-game.");
        return true;
    }
}
