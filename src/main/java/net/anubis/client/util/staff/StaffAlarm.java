package net.anubis.client.util.staff;

import java.util.ArrayDeque;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.sound.SoundManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.sound.SoundCategory;

@Environment(EnvType.CLIENT)
public final class StaffAlarm {
    public static final String BEEP = "Beep";
    public static final String BELL = "Bell";
    public static final String GUARDIAN = "Guardian";
    public static final String OFF = "Off";
    private static final int SIREN_INTERVAL = 4;
    private static final float SIREN_HIGH = 1.5f;
    private static final float SIREN_LOW = 1.0f;
    private static final int BEEP_INTERVAL = 3;
    private static final float BEEP_PITCH = 1.6f;
    private static final int BELL_INTERVAL = 10;
    private static final int GUARDIAN_INTERVAL = 60;
    private static final int MAX_RINGING = 8;
    private String mode = "Off";
    private float volume;
    private int ticksLeft;
    private int step;
    private final ArrayDeque<SoundInstance> ringing = new ArrayDeque(8);

    public void start(String mode, float seconds, float volume) {
        if (mode == null || OFF.equals(mode) || volume <= 0.0f || seconds <= 0.0f) {
            return;
        }
        int ticks = Math.max(1, Math.round(seconds * 20.0f));
        this.volume = Math.min(1.0f, volume);
        if (this.isPlaying() && mode.equals(this.mode)) {
            this.ticksLeft = Math.max(this.ticksLeft, ticks);
            return;
        }
        this.stop();
        this.mode = mode;
        this.ticksLeft = ticks;
        this.step = 0;
    }

    public void tick() {
        if (this.ticksLeft <= 0) {
            return;
        }
        int interval = StaffAlarm.interval(this.mode);
        if (this.step % interval == 0) {
            this.play(this.step / interval);
        }
        ++this.step;
        if (--this.ticksLeft == 0) {
            this.step = 0;
        }
    }

    public void stop() {
        this.ticksLeft = 0;
        this.step = 0;
        if (this.ringing.isEmpty()) {
            return;
        }
        SoundManager sounds = MinecraftClient.getInstance().getSoundManager();
        if (sounds != null) {
            this.ringing.forEach(arg_0 -> ((SoundManager)sounds).stop(arg_0));
        }
        this.ringing.clear();
    }

    public boolean isPlaying() {
        return this.ticksLeft > 0;
    }

    private void play(int note) {
        SoundEvent sound;
        SoundManager sounds = MinecraftClient.getInstance().getSoundManager();
        if (sounds == null) {
            return;
        }
        float pitch = switch (this.mode) {
            case BEEP -> {
                sound = (SoundEvent)SoundEvents.BLOCK_NOTE_BLOCK_BIT.value();
                yield 1.6f;
            }
            case BELL -> {
                sound = SoundEvents.BLOCK_BELL_USE;
                yield 1.0f;
            }
            case GUARDIAN -> {
                sound = SoundEvents.ENTITY_ELDER_GUARDIAN_CURSE;
                yield 1.0f;
            }
            default -> {
                sound = (SoundEvent)SoundEvents.BLOCK_NOTE_BLOCK_PLING.value();
                yield note % 2 == 0 ? 1.5f : 1.0f;
            }
        };
        PositionedSoundInstance instance = new PositionedSoundInstance(sound.id(), SoundCategory.MASTER, this.volume, pitch, SoundInstance.createRandom(), false, 0, SoundInstance.AttenuationType.NONE, 0.0, 0.0, 0.0, true);
        if (this.ringing.size() >= 8) {
            this.ringing.removeFirst();
        }
        this.ringing.addLast((SoundInstance)instance);
        sounds.play((SoundInstance)instance);
    }

    private static int interval(String mode) {
        return switch (mode) {
            case BEEP -> 3;
            case BELL -> 10;
            case GUARDIAN -> 60;
            default -> 4;
        };
    }
}
