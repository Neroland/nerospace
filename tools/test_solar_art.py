import unittest

import gen_solar_art as art


def data(img):
    return img.size, img.tobytes()


class SolarArtTest(unittest.TestCase):
    def test_every_world_has_its_four_blocks_ore_and_raw(self):
        for world, ids in art.WORLDS.items():
            for block in ids[:4]:
                self.assertIn(block, art.BLOCKS, world)
            self.assertIn("block/%s.png" % ids[4], art.CORE, world)
            self.assertIn("item/%s.png" % ids[5], art.CORE, world)
            self.assertIn(world + "_compass", art.ITEMS)

    def test_blocks_and_ores_are_opaque_16px(self):
        makers = list(art.BLOCKS.values()) + [m for n, m in art.CORE.items() if n.startswith("block/")]
        for make in makers:
            img = make()
            self.assertEqual((16, 16), img.size)
            self.assertEqual((255, 255), img.getchannel("A").getextrema())

    def test_items_are_16px_on_a_clear_background(self):
        makers = list(art.ITEMS.values()) + [m for n, m in art.CORE.items() if n.startswith("item/")]
        for make in makers:
            img = make()
            self.assertEqual((16, 16), img.size)
            self.assertEqual(0, img.getpixel((0, 0))[3])
            self.assertEqual(0, img.getpixel((15, 15))[3])

    def test_renders_are_reproducible(self):
        for make in list(art.BLOCKS.values()) + list(art.ITEMS.values()) + list(art.CORE.values()):
            self.assertEqual(data(make()), data(make()))
        self.assertEqual(data(art.render_body("pluto", 32, "icon")), data(art.render_body("pluto", 32, "icon")))

    def test_ores_are_distinct(self):
        ores = [n for n in art.CORE if n.startswith("block/")]
        self.assertEqual(len(ores), len({art.CORE[n]().tobytes() for n in ores}))

    def test_square_body_is_a_hard_edged_square_of_the_disc_size(self):
        img = art.render_body("mercury", art.SKY_SIZE, "square")
        half = int(round(art.BODY_RADIUS["mercury"] * art.SKY_SIZE / 2.0))
        lo, hi = art.SKY_SIZE // 2 - half, art.SKY_SIZE // 2 + half
        self.assertEqual((lo, lo, hi, hi), img.getbbox())
        self.assertEqual({0, 255}, set(img.getchannel("A").tobytes()))


if __name__ == "__main__":
    unittest.main()
