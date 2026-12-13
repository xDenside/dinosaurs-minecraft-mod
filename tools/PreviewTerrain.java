import com.xdenside.dinosaurs.world.delta.DeltaTerrain;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Offline map of the delta. Args: output.png seed blocksAcross pixels [valley]. See docs/ARCHITECTURE.md. */
public class PreviewTerrain {
    public static void main(String[] a) throws Exception {
        DeltaTerrain t = new DeltaTerrain(Long.parseLong(a[1]));
        int size = Integer.parseInt(a[3]);
        double step = Double.parseDouble(a[2]) / size;
        boolean valley = a.length > 4;        // a fifth word: the first hidden valley instead of the start
        int cx = valley ? (int) t.nearestValley(0, 0).x() : 0, cz = valley ? (int) t.nearestValley(0, 0).z() : 0;
        int[] palette = {0x2f7f86, 0x93b757, 0xd79ab0, 0x3c7a35, 0x5b5552, 0x2fa08a, 0x8fa85a, 0x62e08a};
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
        long start = System.nanoTime();
        for (int py = 0; py < size; py++) for (int px = 0; px < size; px++) {
            int x = cx + (int) ((px - size / 2) * step), z = cz + (int) ((py - size / 2) * step);
            var s = t.sample(x, z);
            double hx = t.sample(x + 2, z).height() - s.height(), hz = t.sample(x, z + 2).height() - s.height();
            double light = Math.clamp(1 - 0.22 * hx - 0.22 * hz, 0.45, 1.45);
            int c = palette[s.zone().ordinal()];
            if (s.height() < 62.9) light = 0.6 + 0.4 * Math.clamp((s.height() - 54) / 9, 0, 1);
            else if (s.shore() < 0.25) c = 0xd9c68f;
            if (s.lava() > 0) { c = 0xff7a1a; light = 1; }
            if (x * x + z * z < 25 * step * step) { c = 0xff00ff; light = 1; }
            img.setRGB(px, py, ch(c >> 16, light) << 16 | ch(c >> 8, light) << 8 | ch(c, light));
        }
        System.out.printf("%.1f us/sample%n", (System.nanoTime() - start) / 3e3 / size / size);
        ImageIO.write(img, "png", new File(a[0]));
    }
    static int ch(int c, double l) { return (int) Math.min(255, (c & 255) * l); }
}
