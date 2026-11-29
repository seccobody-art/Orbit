package dev.orbit;

import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class OrbitSkinManager {

    private static final Identifier TEXTURE_ID = Identifier.fromNamespaceAndPath("orbit", "custom_skin");

    private static ClientAsset.Texture body;
    private static PlayerModelType model = PlayerModelType.WIDE;
    private static boolean savedLoaded = false;

    private OrbitSkinManager() {}

    public static PlayerSkin override(PlayerSkin original) {
        if (!savedLoaded) {
            savedLoaded = true;
            loadSaved();
        }
        if (body == null || original == null) return original;
        return new PlayerSkin(body, original.cape(), original.elytra(), model, original.secure());
    }

    public static boolean apply(Path png, boolean slim) {
        if (!install(png, slim)) return false;
        save(png, slim);
        return true;
    }

    private static boolean install(Path png, boolean slim) {
        try (InputStream in = Files.newInputStream(png)) {
            NativeImage img = NativeImage.read(in);
            if (img.getWidth() != 64 || img.getHeight() != 64) {
                img.close();
                return false;
            }
            opaque(img, 0, 0, 32, 16);
            opaque(img, 0, 16, 64, 32);
            opaque(img, 16, 48, 48, 64);

            DynamicTexture tex = new DynamicTexture(() -> "orbit_skin", img);
            Minecraft.getInstance().getTextureManager().register(TEXTURE_ID, tex);
            body = new ClientAsset.ResourceTexture(TEXTURE_ID, TEXTURE_ID);
            model = slim ? PlayerModelType.SLIM : PlayerModelType.WIDE;
            return true;
        } catch (IOException | RuntimeException e) {
            OrbitClient.LOGGER.error("Skin yuklenemedi", e);
            return false;
        }
    }

    private static void opaque(NativeImage img, int x0, int y0, int x1, int y1) {
        for (int y = y0; y < y1; y++) {
            for (int x = x0; x < x1; x++) {
                img.setPixel(x, y, img.getPixel(x, y) | 0xFF000000);
            }
        }
    }

    private static Path saveFile() {
        return FabricLoader.getInstance().getGameDir().resolve("orbit").resolve("selected.properties");
    }

    private static void save(Path png, boolean slim) {
        try {
            Path f = saveFile();
            Files.createDirectories(f.getParent());
            Properties p = new Properties();
            p.setProperty("path", png.toAbsolutePath().toString());
            p.setProperty("slim", Boolean.toString(slim));
            try (Writer w = Files.newBufferedWriter(f, StandardCharsets.UTF_8)) {
                p.store(w, "Orbit secili skin");
            }
        } catch (IOException e) {
            OrbitClient.LOGGER.error("Secim kaydedilemedi", e);
        }
    }

    private static void loadSaved() {
        try {
            Path f = saveFile();
            if (!Files.exists(f)) return;
            Properties p = new Properties();
            try (Reader r = Files.newBufferedReader(f, StandardCharsets.UTF_8)) {
                p.load(r);
            }
            String path = p.getProperty("path");
            if (path == null) return;
            Path png = Path.of(path);
            if (Files.exists(png)) {
                install(png, Boolean.parseBoolean(p.getProperty("slim", "false")));
            }
        } catch (IOException | RuntimeException e) {
            OrbitClient.LOGGER.error("Kayitli skin okunamadi", e);
        }
    }
  }
