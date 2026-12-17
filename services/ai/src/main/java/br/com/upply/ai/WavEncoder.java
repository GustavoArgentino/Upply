package br.com.upply.ai;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

/** Empacota PCM 16-bit little-endian mono em WAV (RIFF/WAVE, formato 1 = PCM). */
final class WavEncoder {
    private WavEncoder() {}

    static byte[] wrap(byte[] pcm, int sampleRate) {
        int channels = 1, bits = 16;
        int byteRate = sampleRate * channels * bits / 8;
        ByteBuffer b = ByteBuffer.allocate(44 + pcm.length).order(ByteOrder.LITTLE_ENDIAN);
        b.put("RIFF".getBytes(StandardCharsets.US_ASCII));
        b.putInt(36 + pcm.length);
        b.put("WAVE".getBytes(StandardCharsets.US_ASCII));
        b.put("fmt ".getBytes(StandardCharsets.US_ASCII));
        b.putInt(16);
        b.putShort((short) 1);
        b.putShort((short) channels);
        b.putInt(sampleRate);
        b.putInt(byteRate);
        b.putShort((short) (channels * bits / 8));
        b.putShort((short) bits);
        b.put("data".getBytes(StandardCharsets.US_ASCII));
        b.putInt(pcm.length);
        b.put(pcm);
        return b.array();
    }

    static boolean isWav(byte[] d) {
        return d.length > 12 && d[0] == 'R' && d[1] == 'I' && d[2] == 'F' && d[3] == 'F'
            && d[8] == 'W' && d[9] == 'A' && d[10] == 'V' && d[11] == 'E';
    }
}
