package dev.isxander.yacl3.gui.image.impl;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.isxander.yacl3.gui.image.ImageRenderer;
import dev.isxander.yacl3.gui.image.ImageRendererFactory;
import dev.isxander.yacl3.gui.utils.GuiUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;

import java.io.FileInputStream;
import java.nio.file.Path;

//? if >=26.4 {
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
//?} else {
/*import net.minecraft.client.renderer.texture.DynamicTexture;
*///?}

public class DynamicTextureImage implements ImageRenderer {
    protected static final TextureManager textureManager = Minecraft.getInstance().getTextureManager();

    protected NativeImage image;
    //? if >=26.4 {
    protected TextureResources texture;
    //?} else {
    /*protected DynamicTexture texture;
    *///?}
    protected final Identifier uniqueLocation;
    protected final int width, height;
    protected final boolean textureFiltering;

    public DynamicTextureImage(NativeImage image, Identifier location, boolean textureFiltering) {
        RenderSystem.assertOnRenderThread();

        this.image = image;
        //? if >=26.4 {
        this.texture = TextureResources.from2dImage(location::toString, image);
        //?} else {
        /*this.texture = new DynamicTexture(location::toString, image);
        *///?}
        this.textureFiltering = textureFiltering;
        this.uniqueLocation = location;
        //? if >=26.4 {
        textureManager.registerProvider(this.uniqueLocation, new ExternalTextureProvider(this.texture));
        //?} else {
        /*textureManager.register(this.uniqueLocation, this.texture);
        *///?}
        this.width = image.getWidth();
        this.height = image.getHeight();
    }

    @Override
    public int render(GuiGraphicsExtractor graphics, int x, int y, int renderWidth, float tickDelta) {
        if (image == null) return 0;

        float ratio = renderWidth / (float)this.width;
        int targetHeight = (int) (this.height * ratio);

        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(ratio, ratio);

        graphics.blit(
                GuiUtils.guiTexturedPipeline(),
                uniqueLocation,
                0, 0,
                (float) 0, (float) 0,
                this.width, this.height,
                this.width, this.height
        );

        graphics.pose().popMatrix();

        return targetHeight;
    }

    @Override
    public void close() {
        image.close();
        image = null;
        textureManager.release(uniqueLocation);
        //? if >=26.4 {
        // external providers don't own their texture, so the manager won't close it
        texture.close();
        //?}
        texture = null;
    }

    public static ImageRendererFactory fromPath(Path imagePath, Identifier location, boolean textureFiltering) {
        return (ImageRendererFactory.OnThread) () -> () -> new DynamicTextureImage(NativeImage.read(new FileInputStream(imagePath.toFile())), location, textureFiltering);
    }
}
