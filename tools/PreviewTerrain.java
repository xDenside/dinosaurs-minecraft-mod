import com.xdenside.dinosaurs.world.delta.DeltaTerrain;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Offline map of the delta. Args: output.png seed blocksAcross pixels [valley|forest|snow|sea|swamp|badlands|canyon|x z]. See docs/ARCHITECTURE.md. */
public class PreviewTerrain {
    public static void main(String[] a) throws Exception {
        DeltaTerrain t = new DeltaTerrain(Long.parseLong(a[1]));
        int size = Integer.parseInt(a[3]);
        double step = Double.parseDouble(a[2]) / size;
        boolean valley = a.length > 4 && a[4].equals("valley");        // a fifth word: the first hidden valley instead of the start
        int cx = valley ? (int) t.nearestValley(0, 0).x() : 0, cz = valley ? (int) t.nearestValley(0, 0).z() : 0;
        if (a.length == 5 && !valley) { double[] at = a[4].equals("snow") ? t.firstSnow() : a[4].equals("sea") ? t.firstShore() : a[4].equals("forest") ? t.firstForest()
                : t.firstLand(DeltaTerrain.Land.valueOf(a[4].toUpperCase()));  cx = (int) at[0]; cz = (int) at[1]; }
        if (a.length == 6) { cx = Integer.parseInt(a[4]); cz = Integer.parseInt(a[5]); }
        int[] palette = {0x2f7f86, 0x93b757, 0xd79ab0, 0x3c7a35, 0x5b5552, 0x2fa08a, 0x8fa85a, 0x62e08a, 0x2f6b4a, 0x8a9088, 0x35708f, 0xe6eef2, 0xa9c4b8, 0x9fd4ee, 0xe8d9a0, 0x1f5f9a, 0x55663a, 0x3a3436, 0xc0643a};
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
        long start = System.nanoTime();
        for (int py = 0; py < size; py++) for (int px = 0; px < size; px++) {
            int x = cx + (int) ((px - size / 2) * step), z = cz + (int) ((py - size / 2) * step);
            var s = t.sample(x, z);
            double hx = t.sample(x + 2, z).height() - s.height(), hz = t.sample(x, z + 2).height() - s.height();
            double light = Math.clamp(1 - 0.22 * hx - 0.22 * hz, 0.45, 1.45);
            int c = palette[s.zone().ordinal()];
            if (s.height() < 62.9 && s.zone().sea()) { c = 0x2f8fb0; light = 0.35 + 0.75 * Math.clamp((s.height() - 26) / 37, 0, 1); }
            else if (s.height() < 62.9) light = 0.6 + 0.4 * Math.clamp((s.height() - 54) / 9, 0, 1);
            else if (s.zone().sea() && s.height() > 75) c = 0xc9c3b0;
            else if (s.shore() < 0.25) c = 0xd9c68f;
            if (s.zone() == DeltaTerrain.Zone.SWAMP && s.height() < 62.9) { c = 0x4f5a34; }
            if (s.zone().far()) light *= 0.7 + Math.clamp((s.height() - 66) / 70, 0, 0.6);
            if (s.lava() > 0) { c = 0xff7a1a; light = 1; }
            if (x * x + z * z < 25 * step * step) { c = 0xff00ff; light = 1; }
            img.setRGB(px, py, ch(c >> 16, light) << 16 | ch(c >> 8, light) << 8 | ch(c, light));
        }
        System.out.printf("%.1f us/sample%n", (System.nanoTime() - start) / 3e3 / size / size);
        ImageIO.write(img, "png", new File(a[0]));
    }
    static int ch(int c, double l) { return (int) Math.min(255, (c & 255) * l); }
}
