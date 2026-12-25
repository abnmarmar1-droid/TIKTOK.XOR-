package app.morphe.extension.tiktok.interaction;

import android.graphics.*;
import android.os.SystemClock;
import android.util.Base64;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;

import app.morphe.extension.tiktok.settings.Settings;

/** The XOR logo with orbiting arcs and twinkling stars, in place of TikTok's two dots. */
@SuppressWarnings("unused")
public final class LogoLoading {
    private static final String LOGO =
            "/9j/4AAQSkZJRgABAQAAAQABAAD/2wBDAAUDBAQEAwUEBAQFBQUGBwwIBwcHBw8LCwkMEQ8SEhEPERETFhwXExQaFRERGCEYGh0d" +
            "Hx8fExciJCIeJBweHx7/2wBDAQUFBQcGBw4ICA4eFBEUHh4eHh4eHh4eHh4eHh4eHh4eHh4eHh4eHh4eHh4eHh4eHh4eHh4eHh4e" +
            "Hh4eHh4eHh7/wAARCADAAMADASIAAhEBAxEB/8QAHwAAAQUBAQEBAQEAAAAAAAAAAAECAwQFBgcICQoL/8QAtRAAAgEDAwIEAwUF" +
            "BAQAAAF9AQIDAAQRBRIhMUEGE1FhByJxFDKBkaEII0KxwRVS0fAkM2JyggkKFhcYGRolJicoKSo0NTY3ODk6Q0RFRkdISUpTVFVW" +
            "V1hZWmNkZWZnaGlqc3R1dnd4eXqDhIWGh4iJipKTlJWWl5iZmqKjpKWmp6ipqrKztLW2t7i5usLDxMXGx8jJytLT1NXW19jZ2uHi" +
            "4+Tl5ufo6erx8vP09fb3+Pn6/8QAHwEAAwEBAQEBAQEBAQAAAAAAAAECAwQFBgcICQoL/8QAtREAAgECBAQDBAcFBAQAAQJ3AAEC" +
            "AxEEBSExBhJBUQdhcRMiMoEIFEKRobHBCSMzUvAVYnLRChYkNOEl8RcYGRomJygpKjU2Nzg5OkNERUZHSElKU1RVVldYWVpjZGVm" +
            "Z2hpanN0dXZ3eHl6goOEhYaHiImKkpOUlZaXmJmaoqOkpaanqKmqsrO0tba3uLm6wsPExcbHyMnK0tPU1dbX2Nna4uPk5ebn6Onq" +
            "8vP09fb3+Pn6/9oADAMBAAIRAxEAPwD6Dooor6AsKKKKACiiigAooooAKKKKACiiigAooo5PQE/QUAJkUZFG0/3W/I0bT/db8jTs" +
            "h2FyKKTaw6gj8KWkFgqC6vLS0wbq6gtwehlkVM/mayfHuu/8I54VvdWVVeWNQsKt0LscLn27/hXjfhLwNrPj+ObX9W1gxJJIyrLI" +
            "hkeQjrgZAVR0ropUFKLnJ2Q+U9/ikjljEkTq6HoykEH8RTq8B0qbW/hh45g0y8uvO025Zd6qT5ckbHG8A/dYH+XevfR19amtR9m1" +
            "Z3TBqyFooorEkKKKKACiiigAooooAKKKKACijNFABRRRQAV4H8bdQ1Q/ENrCC/uYo1hhWNEmZFBYZJwD6175Xz58ZP8Akq5/3Lf/" +
            "ANBruy6KlWs+xUNzn/sniL/oK3H/AIFyf40fZPEX/QWuP/AuStvI9KMj0r3/AGMOxvyoT4W6pqlj8SNPsrvUbmSOZzDIjTsytlTj" +
            "qfXFfRPavlvUp5NK8SWOrxA5ikSUfVD0/Kvp6zuobyzhvIG3QzxrIh9VIyK8TM6fLNNGctDA+J2hzeIfBd7p1sN1z8ssK5+86HIH" +
            "48ivL/hp8R7fwtpD6DrVhdlbeRzG0SjepJyVZTjvmvdM54xWLrXhPw3rM5uNU0a0uZu8jLhj9SME1zUq0VFwqK6JT7ni+oXl58T/" +
            "AIiWYs7N4bOAKp3cmOINuZmI4yfT6V9BAAdOlU9I0jTdItvs+mWEFnCTkrEgXJ9Se/41dFTXqqdlFWSB7BRRRWBAUUUUAFFFFABR" +
            "RRQAVDe3MVpaTXc7bYoI2kc+gAyap+JNbsPD+jzapqTskERAwq5ZmPAUD1NeN+M/iZfeKbKfQtC0aZIbobGbmSZlz0AXgA/jW9Gh" +
            "Kq7rYtI0PCfxZ1TUPGEFpqMNpHpt3N5SBUw0Wfuktnntn617Ln2r561r4d6vp3gzTNXgsp31He7XcKDLxKeUOB6Y5+tdN4b+MiR7" +
            "LXxHpckToArTwc9O7IefyNdNfDxqe9RBq57BRUdrPFc2sVzA4kilQOjDoykZBqSvPJCvnz4yf8lWP+5b/wDoNfQdfPvxk/5Ksf8A" +
            "cg/9Br0Mt/jfIcdyCgdaKK+jOgp65Zm6sWVBmRPnX+or0H4C+KVu9Nbw1ey4ubUFrXceXj7qPdf5H2rix1rD1CC70vUY9Z0uVoZY" +
            "nEgZOqN6j2rkxeH9tC3UmUbo+owMGs/xPcXlp4d1G509PMu4rZ3hXGcsAccVzfw28fWPim0S3uGjttWRf3kGcCT/AGk9R7dRXabu" +
            "eBXzcoSpztJGL0Z8r+Hte8QReJ7a9tb+7mvZLhQQZGbzSTgqR3B9K+qRnPPWsq08P6Fa6k2pW2j2MN4SSZ0hAfJ689q1AcnpWuJr" +
            "Kq1ZWHLVC0UUVzEBRRRQAUUUUAFGeaOT0Ga8p+M/ivXtB8S6Ta6XeNbQtEJpECg+Yd+3DZ6jA6VpSpurLlQ0j0DxboNl4l0ObSb4" +
            "usUhDK6feRh0YV4x4j8AeI/BMU2u6NrG+3gGXkhYxSoue46EevP4V7783UqcfSq+o2kN/p9xY3ChobiJonHsRitKNedJ26FK54dr" +
            "fxP1a78F6ZbWd40OrSO6XssagPtXhSPQtnt6Grnh/wCEGp6jIL7xJqvlebh3jiJklbP95jwD+dQeEvhZrtt4wt31a3iGm2k3mGUS" +
            "AiYKcqAOvJxnNe59etdNevGl7tHqDdtiKytobKyhs7ZNkMEaxxr6KBgVNRRXnE3Cvn34yf8AJVj/ALlv/wCg19BGvnz4yf8AJVz/" +
            "ALlv/wCg135b/GKhuQ0UUV9IjcKBgjB5B6iiigDFv9HkjmF3pjtFKp3BVbaQfVT2rrvC3xb1jSitl4hs21CNePNHyTAe/Zv0NZYO" +
            "KjnhhnXbNEkg9GFc9XDQqr3kJpM9b0n4l+Db9ATqws3PVLqMxkfj0/Wum0zU9N1JGk06/trtV+8YZQ+PrjpXzbNoVk+ShliOOgbI" +
            "/Wus/ZyO3xHqyg8G0XI9f3leTisBGlByTM3GyPcqKAaK8ozYUUUUCCiiigaOS+J/hzVvEujQWmk6kLKSObfIrOyLIMYwSvPHWvCv" +
            "HHhrVvDeqWtlqt7FczTxiRGSRnAG7b1YZ6ivqIiuP8deArLxXq+n6hcX01u1qNjoigiRN27HPQ5zzXZhcS6T5XsVc5TwX8OfFWke" +
            "JbLUrvXYRbwPukSKeRy4/u4YYwa9apSPSormaG2hae4mjhiT7zyMFUfiawqVJVZXYrkmKWuC174r+FNOZo7WebU5Rxi2T5P++jgf" +
            "lmuUvPjdcFiLLw/CBngzXBJx9FFaQwdaa0iCi2e0UV4b/wALq1zILaJp23/fkFeteDtaHiHw1ZawIPINyhJj3Z2kEg8/hSrYapRV" +
            "5ITi0bFfPvxk/wCSrH/ct/8A0GvoKvnz4yf8lWP+7B/6DW+W/wAb5FQ3IaBRQK+kRuZ2rarFYuIwnmy4yRnAA+tQ2GvW8zbJ18k9" +
            "mzlTWj8O7eC8+LNpDdQpNGJXbY4yCVQkcGvXPGPw58PeIlaYQjT73HE9uoG4/wC0vQ/oa86tjlRqcskQ5WZ5ShDgMhDKehBzS7fe" +
            "jXPh74y8Ou8tlE2oWo532vzce8Z5H4ZrBTXri3k8q+tCsi9Rgo35GumniIVF7rKTTN1hgH6Vrfs5f8jJq3/Xmv8A6MrlV16xcHcJ" +
            "UOO65/lXVfs48+JdW5/5c1/9GVhjmvYyFLY9yFLQBRXzZgwooooEFFFFABSUtec/F7x9/wAI9D/ZGkuDqsy/PIOfs6nv/vHsO3Wt" +
            "KVOVSXLEpIvfEP4i6d4Y32NsFvdUx/qgfki9C5/9lHP0rxnVtQ8SeL7gXOq3rmHOUQ/LGn+6g/nUWk6UXb7bqBaSVzuCuckk929T" +
            "W1njHavocNgoUlrqzVQSM+00KxiAZ1aZvVzx+Qq7HDDHxHFGo9lAqQMaSuxIsy/FA/4lf/bRf617b8HOPhtpB/2H/wDQ2rxPxT/y" +
            "Cx0/1q/1r2z4O/8AJNdI/wBx/wD0Nq8rNv4aM6mx2FfPnxk/5Ksf923/APQa+gxXz78Zf+SrH/dt/wD0GuLLf43yIhuQGgUGgda+" +
            "kRuJ8Lv+Sv23+/L/AOgGvokdBXzr8L/+Sv23+/L/AOizX0UOgr5zMv4pjPcAMVT1PSdL1NSuo6da3YP/AD2iDH8zzV2iuBNrYzTO" +
            "OvPhj4JuSWOjiAn/AJ4TOg/LOK0PCXg3QvC8k8uk28qSTgLI8kpc4HIAz0Ga6GirdWbVmykwooorMTCiiigQUhODS0hFA0rmL411" +
            "+Dw14butWmAZkG2GM/xyH7o/qfYGvnXS47jVtRm1jUnM0skhcs38bnqfoK7L9oDWJL7xHZ+HrdiUtVDSAHgyP0/JcfnWLbQrbwJA" +
            "gwqACvfy2gow53uzaCJCe1FHes7XdRFlCFjI89x8o/uj1r027Fk9/qFpZDEz5fsi8msyLVtRvZTDpunvI3oiNI35Cu3+GnwyOqxJ" +
            "rfibzRby4eG2zhpR/ec9QD2HU17Lpun2Om2622n2kNrCvRIkCj9OteViMyUHyxVzNz7HzPf6V4vubYLc6FqPlZB/482H9K96+Fll" +
            "daf4A0q1vYJIJ1jYtG4wy5YkZHbg102TnqadXm4jFyrxs0Q5X3Cvn34y/wDJVj/uQf8AoNfQVfPvxk/5Ksf9y3/9BrTLf4wQ3IKK" +
            "KB1r6RG4nwu/5K/a/wDXSX/0A19EjoK+dvhd/wAlftf+ukv/AKAa+iR0FfO5l/FRjPcWiiivOMwooooAKKKKACiiigApRjIBpKju" +
            "m2W0zjqsbH8gaaVxo+Zr26bV/iBqWoOchriV1z2AO1f0ArUNc/4VPmXlzIRyVz+ZroO9fW0YqMUkdCWgvAXJqP4Y6Ivivx15l0m+" +
            "ytR58qnowBwi/if0BpmpEpp1wwPIib+Vdp+zdAi6VrF1gb2njiP0Ck/zNc2PqOFJtEz2PWQMcDFOFGBRXzZi3cMCiiikIK+ffjJ/" +
            "yVU/7lv/AOg19BV8+fGQ/wDF1j/u2/8A6DXflv8AGLhuQ0CiivpDcT4Xf8lftf8Afl/9ANfRI6Cvnb4Xj/i79r/vy/8AoBr6JHQV" +
            "87mX8VGM9xaKKK84zCiiigAooooAKKKKACmyJ5kbR/31K/mMU6j3oWg0fK/h9Db6zeWzDDLuXHurYxW+etV/H1kdB+KF6pG2Gebz" +
            "k/3ZBn9Dn8qt7QetfW0JqUE0dEdUQ3cfnWksWM70I/Suk/Zw1BUutW0iRgruEnQHvt+Vv5isLHpWLBe3fhbxXba1ZD5Vk3bezA/e" +
            "Q/WssXS9rTcUKa0Pp+is7w5rVjr+kQanp0okhlHI/iRu6sOxFaNfMNNOzOcKKKKQCHPGK+bvG96utfFO9niYNFHNsVh0IjGM/mDX" +
            "rfxW8ZQ+GdHe1tpQdVuUIgQcmMHgyH6dvU14t4Ys2jia8lyXlHy5649fxr18sou/OzWCZsevFdf4E8K2+r20upalK0dnGSoCtt3E" +
            "DJJPYCuZ06yvNQn8mytpbiQ9kXOPr6V3njV18J/COaxeRVu7iPyF2nq7n5sfQZrsxtdpKnB6tlzfYsaH4D0K18T2PinQ71niAcuv" +
            "mCVJNykblbtz2ru68i/Z88RxGxn8N3MoEqOZrQMfvKfvKPoece9euGvExMZxm4zd7GLvewtFIKWucTVgooooEFFFFABRRRQAUUUU" +
            "AeWftBeH2u9It/EFsmZbL93PgcmJjwfwP86890S8F3YqWP7xPlf6+tfSF5bw3drLa3EaywyoUkRujKRgivm3xhoN54H8UNCQ8ljL" +
            "lreT/npHnof9of5617OW4jT2cvkbQdjQJNRXUEV1C0My7lP6e9LbyxzwrNEwdWHWnc17OjNDL0bVPEHgzUGu9LnLQN99GGY5B6Mv" +
            "r716ZoXxl0S4iVdYsrqxm/iaIebGT/MVw9VLjS7Cc7nt0BPUrwf0rkrYKnVd2iXFM9cf4reClTcNRuHP91bV8/qK5PxP8ZS6Pb+G" +
            "9PdXbgXF1gke4Qd/qa4kaHp39yQ+3mGrdtZ2ltzBAin1xk/nWMMtpRd3qLkRlw2V9ql8+qa1PJNLK29vMOWc+/oPauq8OWUV/rll" +
            "YynbFLKqNjjA9KoDrW/4X8PazqjfbNOCRLC4KzSNtAYc8etdVVwpU3rYp6I63x74uh8C28Flp2gvN5ke5HA2wJzjDEDJNeH+LPFG" +
            "reKL4XeqTqwXIiijGI4x6Af1617ZrXj1/DTR2XirSmaRxw9uwZZR0LAHisrxt4T0Dxb4RbxP4ZtlguRE0y+XF5YnC/eVl/vcHB9u" +
            "9eRh5RotOcd+plseIwySwyrNDI8ciEMro2CD6g9q9a+HXiP4m6lNAIrcahYbgHnvIgi7c8kPwScfWuZ+DHhu38R+KGe9i82zsoxN" +
            "IjdHYnCqfbOSfpX0ciKiKiKqqowqqMAD2FXjsRFPk5bsbsL3oooryDN6hRRRQIKKKKACiiigBk80VvC888iRRRqWd3OAoHcmuds/" +
            "HXhG9vxY22u2rzs21QcqrH0DEYNcn+0Xd3cPhmwtYSy29xckT44DbVyqn2zk/hXn3iPQfC1n4C03VdO1g3GqzlfNh80HOR8w29V2" +
            "+/Wu2hhoTgnJ7lpaH0kOlZPizw/p3iXR5NN1GPKtyki/fibsyn1/nWd8Kru7vvh/pNxfM7TGIrubksqsQpP4AV09cjvCWnQD5l8R" +
            "aFrfgbVDBdp51pI37qZQfLmH/sre386s6ff216mYX+fuh6ivonUrGz1Kzks7+2iubeQYeORcg/8A1/evJPFvwdkSRrvwtd45z9ln" +
            "fBH+6/8AQ/nXsYbMVa1QtTtocyaKydQi8U+H5PK1bTZ0C8bpYzg/RhxUUPiSJh89s4/3XBFerGrCS0ZSaZt0VknxDaYOIJ/yFV5v" +
            "EYJ2wW3J6b2/oKfOh3O28OeHtQ12Zkswixx48yVzhV/xNdl431P/AIQP4eRWlpdINRO2OA45Y7su2D2xn86q/A251KfRL63v9Pur" +
            "bM3mRTmIorqVxgE9xj9a534r/Dqe1sLjxFa6te6h5I3XCXb73VPVW9B6Yrxa1ZVq/JN2SM27s7S4sPDnxM0fSr6Sfd9ncSPFEw3A" +
            "kfNEw6gZH6V2dvDDbwJbwRpHDGoREUYVVHQAeleXfCf4d2MOmWPiHVGnkvJgJoolkKJGvVc45Y9DzxXqtefXaUuWL0RLdjnvB/hL" +
            "TvC8uoyWDSN9um8xg+P3Y5wgx2GTWhrmtaZodj9t1a8jtYNwUM2TknsAOTWia+dfij4i8Vaq7WOt6Z9htLe7YwD7Oy8gEY3nhuPS" +
            "ro0niKmrCKuz6Fs7iC7tYrq2lSWCVA8bqchlPQipa8h+DHiLxXcT2GjXGmZ0WK2Kx3H2dk2qAdp3nhsnivXhWVWm6UuVg9AooorM" +
            "gKKKKACiiigDN8SaJp/iDSZdM1KHzIJMHIOGRh0ZT2Irz2z+CujRagJrjVry4tgc+SI1QsPQsP6CvVKK1hWqU1aLsO5HawQ2ttHb" +
            "W8SxQxKERFGAoHQCpKKKyBsKKKKATsI6q6FHUMp6qRkH8Kxr3wp4YvWL3OgabIx6nyFB/MYraoxTTa2Y7nMr4C8GBtw8Oafn3Un+" +
            "tamn6DoenkGx0ewtiOhjgUH88ZrSopucn1C4Go7mGK4t5LeeNZIpVKSIwyGUjBBqSilcOYZDHHDAkMSKkcahEVegAGABT6KKQm7h" +
            "XO+P/CsHi7R4tPnu5bUwzCWORFDYOCDkHrwa6KinGTi7rcE7FLQtOh0fRrPSrd3eG0iWJGc8kDuau0UUN3d2AUUUUhBRRRQB/9k=";
    private static final Paint PAINT = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private static Bitmap logo;

    /** True when the logo was drawn and TikTok's dots must not be. */
    public static boolean draw(View view, Canvas canvas) {
        if (!Settings.LOGO_LOADING.get()) return false;
        if (logo == null) {
            byte[] bytes = Base64.decode(LOGO, Base64.DEFAULT);
            logo = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
            if (logo == null) return false;
        }
        // The dots' view is tiny, so its parents must let the logo spill over.
        ViewParent parent = view.getParent();
        for (int i = 0; i < 3 && parent instanceof ViewGroup; i++, parent = parent.getParent()) {
            ((ViewGroup) parent).setClipChildren(false);
            ((ViewGroup) parent).setClipToPadding(false);
        }
        float dp = view.getResources().getDisplayMetrics().density;
        float x = view.getWidth() / 2f, y = view.getHeight() / 2f, r = 24 * dp;
        float t = SystemClock.uptimeMillis() / 1000f;

        Path circle = new Path();
        circle.addCircle(x, y, r, Path.Direction.CW);
        int save = canvas.save();
        canvas.clipPath(circle);
        PAINT.setStyle(Paint.Style.FILL);
        PAINT.setAlpha(255);
        canvas.drawBitmap(logo, null, new RectF(x - r, y - r, x + r, y + r), PAINT);
        canvas.restoreToCount(save);

        PAINT.setColor(0xFF8863D8);
        PAINT.setStyle(Paint.Style.STROKE);
        PAINT.setStrokeWidth(2 * dp);
        PAINT.setStrokeCap(Paint.Cap.ROUND);
        float ring = r + 5 * dp;
        RectF orbit = new RectF(x - ring, y - ring, x + ring, y + ring);
        canvas.drawArc(orbit, t * 160 % 360, 90, false, PAINT);
        canvas.drawArc(orbit, t * 160 % 360 + 180, 90, false, PAINT);

        PAINT.setStyle(Paint.Style.FILL);
        for (int i = 0; i < 4; i++) {
            double angle = -t * .9 + i * Math.PI / 2;
            float size = dp * (2.5f + 2.5f * Math.abs((float) Math.sin(t * 3 + i * 1.3f)));
            star(canvas, x + (float) Math.cos(angle) * (r + 11 * dp),
                    y + (float) Math.sin(angle) * (r + 11 * dp), size);
        }
        view.postInvalidateOnAnimation();
        return true;
    }

    private static void star(Canvas canvas, float x, float y, float s) {
        Path path = new Path();
        path.moveTo(x, y - s);
        path.quadTo(x, y, x + s, y);
        path.quadTo(x, y, x, y + s);
        path.quadTo(x, y, x - s, y);
        path.quadTo(x, y, x, y - s);
        canvas.drawPath(path, PAINT);
    }
}
