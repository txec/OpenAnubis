package net.anubis.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import net.anubis.client.addon.AddonManager;
import net.anubis.client.config.HudTheme;
import net.anubis.client.config.ModuleConfigStore;
import net.anubis.client.config.ProfileAutoLoad;
import net.anubis.client.config.ThemeStore;
import net.anubis.client.donutbets.DonutBetsFeed;
import net.anubis.client.esp.ChunkScanner;
import net.anubis.client.event.impl.PacketAppliedEvent;
import net.anubis.client.event.impl.PacketReceiveNettyEvent;
import net.anubis.client.event.impl.Render2DEvent;
import net.anubis.client.event.impl.TickEvent;
import net.anubis.client.gui.BorderlessFullscreen;
import net.anubis.client.gui.HudLayoutStore;
import net.anubis.client.gui.HudRenderer;
import net.anubis.client.gui.ImGuiScreen;
import net.anubis.client.gui.LoadingScreens;
import net.anubis.client.gui.StaffGhost;
import net.anubis.client.gui.ToggleToasts;
import net.anubis.client.gui.mainmenu.OfficialBuildBanner;
import net.anubis.client.imgui.ImGuiManager;
import net.anubis.client.input.AnubisKeyPolling;
import net.anubis.client.input.ModuleKeybinds;
import net.anubis.client.module.ModuleRegistry;
import net.anubis.client.module.impl.misc.noinvleak.StreamOverlay;
import net.anubis.client.security.OfficialBuild;
import net.anubis.client.util.BlockEntityLeakTracker;
import net.anubis.client.util.CompletionChannel;
import net.anubis.client.util.combat.CombatTarget;
import net.anubis.client.util.netherite.NetheriteChunkTracker;
import net.anubis.client.util.playerbypass.PlayerBypassLightTracker;
import net.anubis.client.util.playerbypass.ProtectedChunkStore;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.input.KeyInput;
import net.minecraft.util.Identifier;
import net.minecraft.client.gui.screen.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.MinecraftClient;
import net.minecraft.sound.SoundEvent;
import net.minecraft.client.option.KeyBinding.Category;
import net.minecraft.client.util.InputUtil.Key;
import net.minecraft.client.util.InputUtil.Type;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Environment(EnvType.CLIENT)
public final class AnubisClientMod implements ClientModInitializer {
   public static final Logger LOGGER = LoggerFactory.getLogger("Anubis");
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   public static final Identifier SPAWNER_NOTIFY_SOUND_ID = Identifier.of("anubis", "spawner_notify");
   public static final SoundEvent SPAWNER_NOTIFY_SOUND = SoundEvent.of(SPAWNER_NOTIFY_SOUND_ID);
   public static final Category KEY_CATEGORY = Category.create(Identifier.of("anubis", "controls"));
   private static KeyBinding openGuiKey;
   private final ModuleKeybinds keybinds = new ModuleKeybinds();
   private static boolean loggedGuiKey;
   private static boolean loggedUnboundFallback;
   private static final Object LEAK_TRACKER_OWNER = new Object();
   private static final Object PLAYER_BYPASS_TRACKER_OWNER = new Object();
   private static final Object NETHERITE_TRACKER_OWNER = new Object();

   public void onInitializeClient() {
      LOGGER.info("[Anubis] Initialising");
      AddonManager.init();
      ImGuiManager.getInstance().setHudRenderer(HudRenderer.getInstance()::render, HudRenderer.getInstance()::hasWork);
      ImGuiManager.getInstance().setStreamRenderer(StreamOverlay::drawFakes, StreamOverlay::hasFakes);
      ImGuiManager.getInstance().setToastRenderer(ToggleToasts::render, ToggleToasts::hasWork);
      ImGuiManager.getInstance().setOverlayRenderer(LoadingScreens::render, LoadingScreens::hasWork);
      ImGuiManager.getInstance().setAlertRenderer(StaffGhost::render, StaffGhost::hasWork);
      Render2DEvent.TYPE.listen(StaffGhost.class, StaffGhost::renderNote);
      ChunkScanner.init();
      PacketReceiveNettyEvent.TYPE.listen(LEAK_TRACKER_OWNER, event -> BlockEntityLeakTracker.ingest(event.packet));
      CompletionChannel.install();
      DonutBetsFeed.start();
      PacketAppliedEvent.TYPE.listen(PLAYER_BYPASS_TRACKER_OWNER, event -> PlayerBypassLightTracker.onPacketApplied(event.packet));
      TickEvent.TYPE.listen(PLAYER_BYPASS_TRACKER_OWNER, event -> PlayerBypassLightTracker.onTick());
      TickEvent.TYPE.listen(BorderlessFullscreen.class, event -> BorderlessFullscreen.tick());
      CombatTarget.install();
      PacketAppliedEvent.TYPE.listen(NETHERITE_TRACKER_OWNER, event -> NetheriteChunkTracker.onPacketApplied(event.packet));
      ToggleToasts.install();
      ProfileAutoLoad.install();
      ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
         HudLayoutStore.getInstance().save();
         ModuleConfigStore.getInstance().saveAndWait();
         ThemeStore.get().save();
         HudTheme.get().save();
         ProtectedChunkStore.get().flushAndWait();
         StreamOverlay.stop();
      });
      openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.anubis.open_gui", Type.KEYSYM, 344, KEY_CATEGORY));
      ModuleConfigStore.getInstance().load();
      OfficialBuild.enforceIfPending();
      OfficialBuildBanner.installVanillaTitleScreen();
      ClientTickEvents.END_CLIENT_TICK.register(client -> OfficialBuild.enforceOnFirstTick());
      AddonManager.configLoaded();
      ClientTickEvents.END_CLIENT_TICK
         .register(
            client -> {
               if (!loggedGuiKey) {
                  loggedGuiKey = true;
                  restoreDefaultGuiKey(client);
                  LOGGER.info(
                     "[Anubis] Click GUI key: {} ({})",
                     openGuiKey.getBoundKeyLocalizedText().getString(),
                     openGuiKey.getBoundKeyTranslationKey()
                  );
               }

               ModuleConfigStore.getInstance().applyPendingEnabled();

               while (openGuiKey.wasPressed()) {
                  toggleGui(client.currentScreen, true);
               }

               this.keybinds
                  .update(ModuleRegistry.all(), AnubisClientMod::isBoundKeyDown, client.currentScreen == null && client.isWindowFocused() && client.player != null);
               ModuleConfigStore.getInstance().tickAutosave();
            }
         );
   }

   public static boolean isGuiKey(long window, KeyInput event) {
      if (openGuiKey == null) {
         return false;
      }

      MinecraftClient client = MinecraftClient.getInstance();
      if (client == null || client.getWindow() == null) {
         return false;
      }

      if (window != client.getWindow().getHandle()) {
         return false;
      }

      if (openGuiKey.matchesKey(event)) {
         return true;
      }

      Key fallback = openGuiKey.isUnbound() ? openGuiKey.getDefaultKey() : null;
      if (fallback != null && fallback.getCategory() == Type.KEYSYM && fallback.getCode() == event.key()) {
         if (!loggedUnboundFallback) {
            loggedUnboundFallback = true;
            LOGGER.info("[Anubis] Click GUI key is unbound; still responding to the default {}", fallback.getLocalizedText().getString());
         }

         return true;
      }

      return false;
   }

   public static boolean isGuiKey(long window, int keycode, int scancode, int mods) {
      return isGuiKey(window, new KeyInput(keycode, scancode, mods));
   }

   public static boolean toggleGuiFromKey() {
      return toggleGui(MinecraftClient.getInstance().currentScreen, false);
   }

   private static boolean toggleGui(Screen current, boolean allowAnyScreen) {
      MinecraftClient client = MinecraftClient.getInstance();
      if (current instanceof ImGuiScreen gui) {
         if (!gui.capturesKeys()) {
            gui.close();
         }

         return false;
      }

      if (current == null) {
         client.setScreen(new ImGuiScreen(null));
         return true;
      }

      if (!allowAnyScreen && !(current instanceof TitleScreen) && !(current instanceof AccessibilityOnboardingScreen)) {
         return false;
      }

      if (ImGuiManager.getInstance().typing()) {
         return false;
      }

      client.setScreen(new ImGuiScreen(current));
      return true;
   }

   public static void dropGuiClicks() {
      while (openGuiKey.wasPressed()) {
      }
   }

   private static void restoreDefaultGuiKey(MinecraftClient client) {
      Path state = FabricLoader.getInstance().getConfigDir().resolve("anubis").resolve("keybinds.json");

      try {
         if (Files.isRegularFile(state)) {
            return;
         }

         if (openGuiKey != null && openGuiKey.isUnbound()) {
            openGuiKey.setBoundKey(openGuiKey.getDefaultKey());
            KeyBinding.updateKeysByCode();
            client.options.write();
            LOGGER.info("[Anubis] Click GUI key was saved as unbound; restored {}", openGuiKey.getBoundKeyLocalizedText().getString());
            return;
         }

         JsonObject marker = new JsonObject();
         marker.addProperty("version", 1);
         marker.addProperty("checkedGuiKey", true);
         Files.createDirectories(state.getParent());

         try (Writer writer = Files.newBufferedWriter(state)) {
            GSON.toJson(marker, writer);
         }
      } catch (IOException | RuntimeException exception) {
         LOGGER.warn("[Anubis] Could not check or restore the Click GUI key", exception);
      }
   }

   private static boolean isBoundKeyDown(int key) {
      MinecraftClient client = MinecraftClient.getInstance();
      return key >= 1000
         ? GLFW.glfwGetMouseButton(client.getWindow().getHandle(), key - 1000) == 1
         : AnubisKeyPolling.isKeyDown(client.getWindow(), key);
   }
}
