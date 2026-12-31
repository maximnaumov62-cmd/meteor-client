/*
 * This file is part of the Meteor Client distribution (https://github.com).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.gui.renderer.packer;

import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.TextureFormat;
import meteordevelopment.meteorclient.renderer.Texture;
import net.minecraft.util.Identifier;
import org.lwjgl.BufferUtils;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.io.IOException;
import java.io.InputStream;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class TexturePacker {
    private static final int maxWidth = 2048;

    private final List<Image> images = new ArrayList<>();

    public GuiTexture add(Identifier id) {
        try {
            InputStream in = mc.getResourceManager().getResource(id).get().getInputStream();
            GuiTexture texture = new GuiTexture();

            try (MemoryStack stack = MemoryStack.stackPush()) {
                ByteBuffer rawImageBuffer = null;

                try {
                    rawImageBuffer = TextureUtil.readResource(in);
                    ((Buffer) rawImageBuffer).rewind();

                    IntBuffer w = stack.mallocInt(1);
                    IntBuffer h = stack.mallocInt(1);
                    IntBuffer ignored = stack.mallocInt(1);

                    ByteBuffer imageBuffer = STBImage.stbi_load_from_memory(rawImageBuffer, w, h, ignored, 4);
                    if (imageBuffer == null) return null;

                    int width = w.get(0);
                    int height = h.get(0);

                    TextureRegion region = new TextureRegion(width, height);
                    texture.add(region);

                    images.add(new Image(imageBuffer, region, width, height, true));

                    if (width > 20) addResized(texture, imageBuffer, width, height, 20);
                    if (width > 32) addResized(texture, imageBuffer, width, height, 32);
                    if (width > 48) addResized(texture, imageBuffer, width, height, 48);
                } catch (IOException e) {
                    e.printStackTrace();
                } finally {
                    if (rawImageBuffer != null) MemoryUtil.memFree(rawImageBuffer);
                }
            }

            return texture;
        } catch (IOException e) {
            e.printStackTrace();
        }

        return null;
    }

    private void addResized(GuiTexture texture, ByteBuffer srcImageBuffer, int srcWidth, int srcHeight, int width) {
        double scaleFactor = (double) width / srcWidth;
        int height = Math.max(1, (int) (srcHeight * scaleFactor));

        ByteBuffer imageBuffer = resizeRGBA8Java(srcImageBuffer, srcWidth, srcHeight, width, height);

        TextureRegion region = new TextureRegion(width, height);
        texture.add(region);

        images.add(new Image(imageBuffer, region, width, height, false));
    }

    private static ByteBuffer resizeRGBA8Java(ByteBuffer src, int srcW, int srcH, int dstW, int dstH) {
        ByteBuffer dst = BufferUtils.createByteBuffer(dstW * dstH * 4);
        double xRatio = (double) (srcW - 1) / Math.max(1, dstW - 1);
        double yRatio = (double) (srcH - 1) / Math.max(1, dstH - 1);

        for (int y = 0; y < dstH; y++) {
            double fy = y * yRatio;
            int y1 = (int) fy;
            int y2 = Math.min(y1 + 1, srcH - 1);
            double dy = fy - y1;

            for (int x = 0; x < dstW; x++) {
                double fx = x * xRatio;
                int x1 = (int) fx;
                int x2 = Math.min(x1 + 1, srcW - 1);
                double dx = fx - x1;

                int idx11 = (y1 * srcW + x1) * 4;
                int idx21 = (y1 * srcW + x2) * 4;
                int idx12 = (y2 * srcW + x1) * 4;
                int idx22 = (y2 * srcW + x2) * 4;

                for (int c = 0; c < 4; c++) {
                    double v11 = src.get(idx11 + c) & 0xFF;
                    double v21 = src.get(idx21 + c) & 0xFF;
                    double v12 = src.get(idx12 + c) & 0xFF;
                    double v22 = src.get(idx22 + c) & 0xFF;

                    double val = (1 - dx) * (1 - dy) * v11
                               + dx * (1 - dy) * v21
                               + (1 - dx) * dy * v12
                               + dx * dy * v22;

                    dst.put((byte) Math.min(255, Math.max(0, Math.round(val))));
                }
            }
        }

        ((Buffer) dst).rewind();
        return dst;
    }

    public Texture pack() {
        int width = 0;
        int height = 0;

        int rowWidth = 0;
        int rowHeight = 0;

        for (Image image : images) {
            if (rowWidth + image.width > maxWidth) {
                width = Math.max(width, rowWidth);
                height += rowHeight;

                rowWidth = 0;
                rowHeight = 0;
            }

            image.x = 1 + rowWidth;
            image.y = 1 + height;

            rowWidth += 1 + image.width + 1;
            rowHeight = Math.max(rowHeight, 1 + image.height + 1);
        }

        width = Math.max(width, rowWidth);
        height += rowHeight;

        ByteBuffer buffer = BufferUtils.createByteBuffer(width * height * 4);

        for (Image image : images) {
            byte[] row = new byte[image.width * 4];

            for (int i = 0; i < image.height; i++) {
                ((Buffer) image.buffer).position(i * row.length);
                image.buffer.get(row);

                ((Buffer) buffer).position(((image.y + i) * width + image.x) * 4);
                buffer.put(row);
            }

            ((Buffer) image.buffer).rewind();
            image.free();

            image.region.x1 = (double) image.x / width;
            image.region.y1 = (double) image.y / height;
            image.region.x2 = (double) (image.x + image.width) / width;
            image.region.y2 = (double) (image.y + image.height) / height;
        }

        ((Buffer) buffer).rewind();

        Texture texture = new Texture(width, height, TextureFormat.RGBA8, FilterMode.LINEAR, FilterMode.LINEAR);
        texture.upload(buffer);

        return texture;
    }

    private static class Image {
        public final ByteBuffer buffer;
        public final TextureRegion region;

        public final int width, height;

        public int x, y;

        private final boolean stb;

        public Image(ByteBuffer buffer, TextureRegion region, int width, int height, boolean stb) {
            this.buffer = buffer;
            this.region = region;
            this.width = width;
            this.height = height;
            this.stb = stb;
        }

        public void free() {
            if (stb) STBImage.stbi_image_free(buffer);
        }
    }
}
