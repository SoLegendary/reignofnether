//
// Source code recreated from a .class file by IntelliJ IDEA
// (powered by FernFlower decompiler)
//

package com.solegendary.reignofnether.particles;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class BigEnchantParticle extends TextureSheetParticle {
    private final double xStart;
    private final double yStart;
    private final double zStart;

    // fast particles travel quickly and straight from (pos + speed) to pos, without the slow drop at the end
    private final boolean fast;

    public BigEnchantParticle(ClientLevel pLevel, double pX, double pY, double pZ, double pXSpeed, double pYSpeed, double pZSpeed) {
        this(pLevel, pX, pY, pZ, pXSpeed, pYSpeed, pZSpeed, false);
    }

    public BigEnchantParticle(ClientLevel pLevel, double pX, double pY, double pZ, double pXSpeed, double pYSpeed, double pZSpeed, boolean fast) {
        super(pLevel, pX, pY, pZ);
        this.fast = fast;

        this.xd = pXSpeed;
        this.yd = pYSpeed;
        this.zd = pZSpeed;
        this.xStart = pX;
        this.yStart = pY;
        this.zStart = pZ;
        this.xo = pX + pXSpeed;
        this.yo = pY + pYSpeed;
        this.zo = pZ + pZSpeed;
        this.x = this.xo;
        this.y = this.yo;
        this.z = this.zo;
        float f = this.random.nextFloat() * 0.6F + 0.4F;
        this.rCol = f;
        this.gCol = f;
        this.bCol = f;

        this.quadSize = 0.4F * (this.random.nextFloat() * 0.5F + 0.3F);
        this.hasPhysics = false;
        this.lifetime = fast ? (int)(Math.random() * 4.0) + 8 : (int)(Math.random() * 10.0) + 30;
    }

    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
    }

    public void move(double pX, double pY, double pZ) {
        this.setBoundingBox(this.getBoundingBox().move(pX, pY, pZ));
        this.setLocationFromBoundingbox();
    }

    @Override
    public int getLightColor(float pPartialTick) {
        return LightTexture.FULL_BRIGHT;
    }

    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.age++ >= this.lifetime) {
            this.remove();
        } else {
            float f = (float)this.age / (float)this.lifetime;
            f = 1.0F - f;
            float f1 = 1.0F - f;
            f1 *= f1;
            f1 *= f1;
            if (fast)
                f1 = 0;
            this.x = this.xStart + this.xd * (double)f;
            this.y = this.yStart + this.yd * (double)f - (double)(f1 * 1.2F);
            this.z = this.zStart + this.zd * (double)f;
            this.setPos(this.x, this.y, this.z);
        }
    }

    @OnlyIn(Dist.CLIENT)
    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprite;

        public Provider(SpriteSet pSprites) {
            this.sprite = pSprites;
        }

        public Particle createParticle(SimpleParticleType pType, ClientLevel pLevel, double pX, double pY, double pZ, double pXSpeed, double pYSpeed, double pZSpeed) {
            BigEnchantParticle enchantmenttableparticle = new BigEnchantParticle(pLevel, pX, pY, pZ, pXSpeed, pYSpeed, pZSpeed);
            enchantmenttableparticle.pickSprite(this.sprite);
            return enchantmenttableparticle;
        }
    }

    @OnlyIn(Dist.CLIENT)
    public static class FastProvider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprite;

        public FastProvider(SpriteSet pSprites) {
            this.sprite = pSprites;
        }

        public Particle createParticle(SimpleParticleType pType, ClientLevel pLevel, double pX, double pY, double pZ, double pXSpeed, double pYSpeed, double pZSpeed) {
            BigEnchantParticle particle = new BigEnchantParticle(pLevel, pX, pY, pZ, pXSpeed, pYSpeed, pZSpeed, true);
            particle.pickSprite(this.sprite);
            return particle;
        }
    }
}
