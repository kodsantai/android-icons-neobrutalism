"""Original line art for popular apps that no upstream icon set covers yet.

Drawn for this pack in the Arcticons manner: a 48 box, line width 1, round caps and joins, solid dots only for eyes and
small marks. Each drawing keeps the silhouette, mascot or lettering that makes the app's own launcher icon recognisable,
reduced to a few lines and drawn by hand, from nobody's artwork. The generator puts them on its tile like any other
icon, and their source is `original`. The launcher components live in data/component_overrides.tsv.
"""
import math

NS = 'xmlns="http://www.w3.org/2000/svg" viewBox="0 0 48 48"'
LINE = 'fill="none" stroke="#000" stroke-width="1" stroke-linecap="round" stroke-linejoin="round"'


def n(v):
    return f"{v:.1f}".rstrip("0").rstrip(".")


def p(*d):
    return "".join(f'<path d="{x}"/>' for x in d)


def c(x, y, r):
    return f'<circle cx="{x}" cy="{y}" r="{r}"/>'


def e(x, y, rx, ry):
    return f'<ellipse cx="{x}" cy="{y}" rx="{rx}" ry="{ry}"/>'


def r(x, y, w, h, rx=0):
    return f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{rx}"/>'


def dot(x, y, q=1.2):
    return f'<circle cx="{x}" cy="{y}" r="{q}" fill="#000"/>'


def rot(deg, x, y, *els):
    return f'<g transform="rotate({deg} {x} {y})">{"".join(els)}</g>'


def star(cx, cy, ro, ri):
    pts = [(cx + (ro if i % 2 == 0 else ri) * math.sin(i * math.pi / 5), cy - (ro if i % 2 == 0 else ri) * math.cos(i * math.pi / 5)) for i in range(10)]
    return "M" + "L".join(f"{n(x)} {n(y)}" for x, y in pts) + "Z"


def svg(*els):
    return f'<svg {NS}><g {LINE}>{"".join(els)}</g></svg>'


def sprinkles(x, y, q):
    """A chocolate ball with sweets, the mark of the King games."""
    return c(x, y, q) + dot(x - q * .4, y - q * .3, .8) + dot(x + q * .3, y - q * .5, .8) + dot(x + q * .1, y + q * .1, .8) + dot(x - q * .3, y + q * .5, .8) + dot(x + q * .5, y + q * .4, .8)


# drawable: (title, category, search aliases, art)
APPS = {
    "flipboard_briefing": ("Briefing", "news", ["Flipboard Briefing"],
                           svg(p("M10 8H40V24H28V40H10Z"))),
    "lords_mobile": ("Lords Mobile", "games", [],
                     svg(p("M11 21C11 11 16 5 24 5s13 6 13 16", "M11 15Q8 12 7 7q4 1 5 5", "M37 15q3-3 4-8-4 1-5 5", "M11 21v7l5 4", "M37 21v7l-5 4", "M20 5v8h8V5", "M24 8l2.5 2.5L24 13l-2.5-2.5Z",
                           "M14 21l9 3", "M34 21l-9 3", "M24 25v5", "M17 33q7-3 14 0q-1 9-7 9t-7-9Z", "M18.5 34.5h11", "M21 34.5v3", "M24 34.5v3", "M27 34.5v3", "M13 32q-1 8 5 12", "M35 32q1 8-5 12"), dot(18, 26, 1.2), dot(30, 26, 1.2))),
    "mixerbox_music_player": ("MixerBox Music Player", "media", ["Music Player MP3"],
                              svg(c(24, 18, 16), p("M15 27V12l9 9 9-9v15", "M4 36h40", "M10 42h6", "M19 42h4", "M26 42h4", "M33 42h5"), c(12.5, 27.5, 2.5), c(30.5, 27.5, 2.5))),
    "abs_workout_fat_burning": ("Abs Workout", "health", ["Lose Belly Fat"],
                                svg(p("M6 4h24l2 8-3 2H7l-3-2Z", "M7 14v24q0 6 5 6h12q5 0 5-6V14", "M18 14v30", "M7 22h22", "M7 29h22", "M7 36h22"), c(38, 12, 7.5), c(38, 12, 5.5), p("M35 9.5h3.2l-1.6 2.2a1.8 1.8 0 1 1-1.6 2.6", "M40 10.5a1.4 2.2 0 1 0 .1 0"))),
    "aaj_tak": ("Aaj Tak", "news", ["Hindi News", "India Today"],
                svg(p("M10 7 44 9 41 40 5 38Z", "M12 16H33", "M16 16v9", "M16 20q-3 0-3 2.5t3 2.5", "M21 16v9", "M26 16v9", "M26 20h5", "M31 16v9",
                      "M18 29H40", "M22 29v9", "M22 34h5", "M27 29v9", "M32 29v9", "M32 34q4-3 7 0", "M36 29v5"))),
    "gunship_strike_3d": ("Gunship Strike 3D", "games", [],
                          svg(p("M3 11 45 7", "M22 18v-5", "M5 28c0-6 5-10 12-10h10c4 0 6 2 8 4l10-5v5l-10 4c-2 5-6 8-12 8H14c-5 0-9-2-9-6Z", "M9 25h8l2-5h-5c-3 0-5 2-5 5Z", "M2 33l3-3", "M19 35h13", "M12 42h22", "M16 37l-1 5", "M29 37l1 5", "M32 38h5", "M3 47q10-6 20-1t22-4"),
                              r(19, 31, 12, 4, 2))),
    "gunship_battle": ("Gunship Battle", "games", ["Gunship Battle Helicopter 3D"],
                       svg(p("M3 9 45 15", "M3 15 45 9", "M24 11v4", "M19 17h10l2 5-1 10-3 4h-6l-3-4-1-10Z", "M20 18h8l1 6H19Z", "M24 24v8", "M8 26h11", "M29 26h11", "M16 42h16", "M20 36l-2 6", "M28 36l2 6", "M24 38v4"),
                           e(7, 26, 3, 3.5), e(41, 26, 3, 3.5), dot(6, 25, .7), dot(8.5, 25, .7), dot(6, 27.5, .7), dot(8.5, 27.5, .7), dot(39.5, 25, .7), dot(42, 25, .7), dot(39.5, 27.5, .7), dot(42, 27.5, .7))),
    "real_bike_racing": ("Real Bike Racing", "games", [],
                         svg(c(10, 36, 7), c(38, 36, 7), c(10, 36, 2), c(38, 36, 2), p("M10 36l4-9q8-8 20-6l6 8-2 7", "M14 27 7 23l-3 2", "M30 20 20 24", "M30 20q-8 3-15 8", "M20 27l5 6 6-3", "M32 19l-4 6"), c(31, 11, 4.5), p("M28.5 10q3-2 5 1", "M33 7l3 1"), c(24, 27, 3.2), p("M22.4 26.2a1 1 0 0 1 2 0l-2 2.6h2", "M25 26.2a1 1 0 0 1 2 0l-2 2.6h2"))),
    "racing_moto": ("Racing Moto", "games", [],
                    svg(c(36, 34, 10), c(36, 34, 6), c(36, 34, 1.5), p("M36 34 24 14", "M24 14l-8-4-6 2", "M8 34h16", "M8 38h18", "M10 34l12-8 8 4-5 9Z", "M10 6l2 2", "M14 3l1 3", "M7 3l3 2", "M10 10l4 11 6 5", "M11 13l12 1"),
                       c(10, 7, 2.5), c(27, 19.5, 3), dot(26, 19.5, .7), dot(28.2, 19.5, .7))),
    "palco_mp3": ("Palco MP3", "media", [],
                  svg(p("M6 22V12h4a3 3 0 0 1 0 6H6", "M14 22l3-10 3 10", "M15 19h4", "M24 12v10h5", "M38 14.5a5 5 0 1 0 0 7", "M6 42V28l5 8 5-8v14", "M21 42V28h4a3.5 3.5 0 0 1 0 7h-4", "M31 29h8l-4 6a4 4 0 1 1-4 5"), c(43, 17, 4))),
    "talking_ginger": ("Talking Ginger", "games", ["Talking Ginger 2"],
                       svg(p("M9 24 8 6l11 6a17 17 0 0 1 10 0l11-6-1 18c1 8-6 18-16 18S8 32 9 24Z", "M11 12l-.5-4 4 2", "M37 12l.5-4-4 2", "M22 28h4l-2 2.5Z", "M15 31q9 11 18 0Z", "M20 37q4-3 8 0",
                             "M6 30l5 1", "M42 30l-5 1"), c(17, 22, 4), c(31, 22, 4), dot(18, 23, 1.6), dot(30, 23, 1.6))),
    "world_cricket_championship_2": ("World Cricket Championship 2", "games", ["WCC2"],
                                     svg(r(11, 8, 7, 24, 3.5), r(20.5, 6, 7, 26, 3.5), r(30, 8, 7, 24, 3.5), p("M9 36h30", "M5 38l2 7 2-5 2 5 2-7", "M25 39a4 4 0 1 0 0 6", "M30 39a3 3 0 0 1 5 2l-5 4h6"))),
    "marvel_future_fight": ("Marvel Future Fight", "games", [],
                            svg(r(13, 2, 22, 8), p("M17 8V4l2 3 2-3v4", "M27 4v4", "M25 6h5", "M5 45V28c0-12 8-18 19-18s19 6 19 18v17", "M15 22h18v10l-9 9-9-9Z", "M18 26h5", "M25 26h5", "M24 27v6", "M20 35h8", "M7 30v6", "M41 30v6"))),
    "dead_trigger_2": ("Dead Trigger 2", "games", [],
                       svg(c(24, 9, 5), dot(22, 8.5, .9), dot(26, 8.5, .9), p("M22 12.5l1 1.5 1-1.5 1 1.5 1-1.5", "M8 31q0-15 16-16t16 16", "M8 31l-3 9", "M40 31l3 9", "M7 6h6", "M10 3v6"),
                          rot(40, 44, 44, r(16, 41, 28, 5, 1), c(33, 37.5, 4), c(33, 37.5, 1.3), p("M16 43.5h-5", "M21 46l-1 7h4l1-7", "M40 46l2 6h-4")), p("M14 28l-4-1 3-3-4-1 4-1-1-4 4 3 3-3 1 4 4 0-3 3"))),
    "picsa_photo_collage": ("Picsa Photo Collage", "photo", ["Photo Editor Collage"],
                            svg(r(6, 12, 30, 30, 1), p("M13 19c-5-1-6 6-4 9l4-3", "M29 19c5-1 6 6 4 9l-4-3", "M20 31v5q2 3 4 0v-5", "M30 12c-2-6 0-9 2-8s2 5 1 8", "M37 13c1-6 4-8 5-5s-1 5-3 7"), c(21, 25, 8), dot(18, 23, 1), dot(24, 23, 1), dot(21, 28, 1.3))),
    "collage_maker_lyrebird": ("Photo Collage Maker", "photo", ["Collage Maker Editor"],
                               svg(r(6, 6, 8, 8), r(16, 6, 16, 8), r(34, 6, 8, 8), r(6, 16, 8, 16), r(16, 16, 16, 16), r(34, 16, 8, 16), r(6, 34, 8, 8), r(16, 34, 16, 8), r(34, 34, 8, 8),
                                   c(24, 23, 4), p("M17 32q0-4 7-4t7 4", "M20 22h3", "M25 22h3"))),
    "dual_space": ("Dual Space", "tools", ["Multiple Accounts"],
                   svg(p("M6 6h12a2 2 0 0 1 2 2v6a2 2 0 0 1-2 2h-6l-3 3v-3H6a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2Z", "M14 12h10a2 2 0 0 1 2 2v5a2 2 0 0 1-2 2h-1v3l-3-3h-6", "M31 22q0-6 6-6t6 6Z", "M35 22q0-7 8-7", "M38 36l-3 5 6-1Z"), c(34, 10, 3.5), c(40.5, 11, 2.6), c(12, 37, 7), c(9, 37, 1.7), c(15, 33, 1.7), c(15, 41, 1.7), p("M10.5 36l3-2.2", "M10.5 38l3 2.2"), c(40, 38, 6), dot(38, 36.5, .9), dot(42, 36.5, .9), p("M37.3 40q2.7 2 5.4 0"))),
    "pet_rescue_saga": ("Pet Rescue Saga", "games", [],
                        svg(c(15, 14, 7), p("M9 11c-4 0-5 6-3 9l4-3", "M21 11c4 0 5 6 3 9l-4-3", "M13 17q2 2 4 0", "M10 21v7h10v-7", "M6 46V32h12v14", "M18 32h12v14H18", "M30 24h14v14H30Z", "M30 38h14v8H30Z"),
                          dot(13, 13, 1), dot(17, 13, 1), dot(15, 15.5, 1.2), c(24, 39, 2.5), p("M24 34v2", "M24 42v2", "M19 39h2", "M27 39h2"), c(37, 31, 2.5), c(34, 28, 1), c(37, 27, 1), c(40, 28, 1), p("M10 38c-3-3-1-5 1-3 2-2 4 0 1 3l-1 2Z"))),
    "candy_crush_jelly_saga": ("Candy Crush Jelly Saga", "games", [],
                               svg(c(14, 11, 7), c(14, 11, 4), r(3, 12, 24, 19, 7), p("M8 19q1-4 5-4"),
                                   sprinkles(35, 20, 9), p("M3 32Q24 28 45 32V43Q24 39 3 43Z", "M9 35v4q0 1.5-2 1.5", "M17 36h-3v4h3M14 38h2", "M20 36v4h3", "M25 36v4h3", "M31 36l2 2.5 2-2.5m-2 2.5v2"))),
    "go_sms_pro": ("GO SMS Pro", "messaging", [],
                   svg(p("M10 4h30c3 0 5 2 5 5v17c0 3-2 5-5 5h-3l4 7-10-7H10c-3 0-5-2-5-5V9c0-3 2-5 5-5Z", "M21 10a6 6 0 1 0 0 8v-4h-3"), c(33, 14, 6.5), dot(30.8, 12.4, 1), dot(35.2, 12.4, 1), p("M30 16.5q3 3 6 0"),
                     p("M10 28h6a7 7 0 0 1 0 14h-4l-5 4v-5a7 7 0 0 1 3-13Z"), dot(9, 35, 1.2), dot(13, 35, 1.2), dot(17, 35, 1.2))),
    "helix_jump": ("Helix Jump", "games", [],
                   svg(p("M16 2v44", "M32 2v44", "M3 6l13 3v8L3 14Z", "M45 6 32 9v8l13-3Z", "M3 31l13 3v8L3 39Z", "M45 31l-13 3v8l13-3Z", "M3 14l13 3", "M45 14 32 17", "M3 39l13 3", "M45 39 32 42"),
                       c(24, 26, 5.5), p("M19 24q5-9 11 0", "M30 24l2 2"), c(24, 16.5, 1.3))),
    "piano_music_keyboard_tiles": ("Piano Music Keyboard & Tiles", "games", ["Piano Tiles"],
                                   svg(p("M4 14h40v30H4Z", "M12 14l-4 30", "M19 14l-2 30", "M26 14l1 30", "M33 14l4 30", "M4 10h40", "M10 14h5l-1 17h-4Z", "M20 14h5l0 17h-4Z", "M34 14h5l1 17h-5Z"))),
    "my_little_pony_magic_princess": ("My Little Pony Magic Princess", "games", [],
                                      svg(p("M22 2 19 14", "M22 2l3 11", "M20.5 8l3-1", "M19 14l-3-7 6 4", "M19 14c8-1 16 4 23 13q1 3-2 4h-4", "M36 31q-4 3-8 2", "M28 33q-2 4-1 9", "M19 14q-8 2-9 12t1 20", "M21 17q-6 4-6 12t0 14", "M17 20q-3 6 0 14",
                                            "M26 19l-3-2", "M27 18l-1-3", "M37 30q2 1 3 0", "M3 45l7-5", "M5 47l8-4", star(38, 8, 4, 1.6)), e(29, 23, 3, 4), dot(29.5, 23.5, 1.6), dot(39, 28, .6))),
    "gangstar_vegas": ("Gangstar Vegas", "games", [],
                       svg(c(37, 15, 9), c(37, 15, 5), c(11, 37, 6.5), c(11, 37, 2.5), p("M11 37 19 25 22 18", "M16 24h10", "M22 18 30 12 38 20", "M20 30 31 24 38 20", "M17 14l5 11", "M15 17l7 8", "M7 13h-6", "M6 16H1"),
                           c(16, 8, 3), p("M13 11 7 12 4 9", "M19 12l6 8", "M7 12 4 10"))),
    "youcam_makeup": ("YouCam Makeup", "photo", [],
                      svg(c(24, 35, 10.5), c(24, 35, 6.5), c(24, 35, 2.5), p("M21 20V15h6v5", "M21 15V9l3-5 3 4v7", "M5 29 4 19l3-2 1 11", "M15 27l-2-18", "M33 27l5-14", "M36 11q3-5 8-1t-6 9"), e(13.5, 8, 2.2, 4), p("M5 40c-3-3 0-5 2-3 2-2 5 1 2 3l-2 2Z", "M39 42c-3-3 0-5 2-3 2-2 5 1 2 3l-2 2Z"))),
    "color_bump_3d": ("Color Bump 3D", "games", [],
                      svg(rot(-35, 24, 22, r(6, 11, 8, 8), r(15, 11, 8, 8), r(24, 11, 8, 8), r(33, 11, 8, 8), r(6, 20, 8, 8), r(15, 20, 8, 8), r(24, 20, 8, 8), r(33, 20, 8, 8), r(6, 29, 8, 8), r(15, 29, 8, 8), r(24, 29, 8, 8), r(33, 29, 8, 8)),
                          c(9, 40, 5.5), p("M6.5 38.5q2-2.5 5-1.5"))),
    "puffin_browser": ("Puffin Browser", "tools", ["Puffin Flash Browser"],
                       svg(p("M4 28C4 13 13 4 25 4c7 0 11 3 13 8", "M10 25c0-8 5-13 13-13s11 3 12 8c0 6-4 10-12 10s-13-1-13-5Z", "M34 11Q45 13 47 27 40 30 33 30 31 20 34 11Z", "M38 15q4 5 4 12", "M41 19q2 4 1 8", "M23 14q4-2 8 0", "M4 28c0 8 3 13 9 16", "M13 44q3-5 8-3q3-3 7 0q3-3 7 1"),
                           c(27, 19, 3.2), c(27, 19, 1.2), p("M31 28q2-2 3 0"))),
    "robbery_bob": ("Robbery Bob", "games", ["Robbery Bob 2 Double Trouble"],
                    svg(p("M11 17c0-8 5-12 13-12s13 4 13 12", "M10 17h28v4H10Z", "M11 21v8c0 7 6 12 13 12s13-5 13-12v-8", "M9 25h30c0 5-4 7-8 6-3 1-11 1-14 0-4 1-8-1-8-6Z", "M18 38q6 5 12 0Z", "M11 46h26"), c(17, 28, 3), c(31, 28, 3), dot(17, 28, 1.2), dot(31, 28, 1.2), c(24, 33, 2))),
    "roll_the_ball": ("Roll the Ball", "games", [],
                      svg(r(5, 5, 38, 38, 2), p("M17.7 5v38", "M30.3 5v38", "M5 17.7h38", "M5 30.3h38", "M11.35 5q0 6.35 6.35 6.35", "M17.7 11.35q6.3 0 6.3 6.35", "M36.65 5q0 6.35-6.35 6.35", "M5 24h12.7", "M24 17.7q0 6.3 6.3 6.3", "M5 36.65h12.7", "M24 30.3v12.7", "M30.3 36.65H43", "M30.3 24H43"), c(24, 25, 3.2))),
    "pregnancy_plus": ("Pregnancy+", "health", ["Pregnancy Tracker"],
                       svg(c(20, 19, 12), p("M8 24C5 37 14 45 28 43", "M31 12q4 2 4 6l2 2-2 1 1 3-3 1", "M24 16q2-2 4 0", "M29 30l7-5", "M30 34l9-3", "M30 38l8-1", "M36 25l2-4"), dot(25, 18.5, .9))),
    "osm_soccer_manager": ("OSM Soccer Manager", "games", ["Online Soccer Manager"],
                           svg(c(24, 15, 12), p("M24 10l4.5 3.3-1.7 5.2h-5.6l-1.7-5.2Z", "M24 10V3", "M28.5 13.3l8-3", "M26.8 18.5l4.7 6.5", "M21.2 18.5 16.5 25", "M19.5 13.3l-8-3", "M25 36c-1-2-7-2-7 1.5s7 2.5 7 6-7 4-8 1.5", "M28 46V36l5 7 5-7v10"), e(8, 41, 5, 5.5))),
    "vlogger_go_viral": ("Vlogger Go Viral", "games", [],
                         svg(p("M3 8V3h5", "M45 8V3h-5", "M3 40v5h5", "M45 40v5h-5", "M6 17v-5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2v5", "M6 17v10h18V17", "M6 46V35q0-5 6-6h8q4 1 4 6v11", "M12 36l5 3-5 3Z"), dot(11, 21, 1.1), dot(19, 21, 1.1), p("M14.5 23.5h1.5v2.5h-1.5Z"), rot(8, 36, 32, r(29, 19, 14, 22, 1.5), c(36, 30, 4), p("M35 28l3 2-3 2Z")), dot(30, 7, 1.3))),
    "clash_of_kings": ("Clash of Kings", "games", [],
                       svg(p("M7 14q0-7 8-8h18q8 1 8 8v20q0 8-8 9H15q-8-1-8-9Z", "M24 6v37", "M7 17 11 9l4 6 4-7 5 6", "M10 24q7-3 14 0", "M24 22v9", "M13 29q3 2 6 0", "M10 36q2 6 5 8", "M14 35q2 6 5 8", "M28 24h10", "M28 17h10"),
                           dot(30, 14, 1), dot(36, 14, 1), dot(30, 33, 1.1), dot(36, 33, 1.1), dot(33, 38, 1.1), dot(14, 21, 1.3), dot(20, 21, 1.3))),
    "dhani": ("Dhani", "finance", ["Indiabulls Dhani"],
              svg(c(6.5, 28, 4), p("M10.5 15v19", "M13.5 15v19", "M13.5 27q0-5 3.5-5t3.5 5v7", "M30 24v10"), c(26, 28, 4), p("M33 22v12", "M33 27q0-5 3.5-5t3.5 5v7", "M43 22v12"), dot(43, 17, 1.2))),
    "candy_crush_friends_saga": ("Candy Crush Friends Saga", "games", [],
                                 svg(p("M5 17c0-8 5-12 12-12s12 4 12 12c0 5-4 9-12 9S5 22 5 17Z", "M7 8C3 5 3 3 7 4", "M27 8c3-3 6-3 5 0", "M10 18q7 13 14 0Z", "M13 22q4 2 8 0", "M12 12q4-3 9 0"), c(13, 14, 2.4), c(22, 14, 2.4), dot(13, 14.6, 1), dot(22, 14.6, 1),
                                     c(17.5, 18, 1.5), sprinkles(38, 11, 8), p("M3 31Q24 26 45 31V43Q24 39 3 43Z", "M5 34v6", "M5 34h3m-3 3h2", "M11 40v-5h2a1.5 1.5 0 0 1 0 3h-2l2 2", "M17 35v5", "M22 35h-3v5h3m-3-2.5h2", "M25 40v-5l3 5v-5", "M31 35v5h1.5a2.5 2.5 0 0 0 0-5Z", "M41 35h-3q-1 0-1 1t1 1.5h1.5q1 0 1 1t-1 1.5h-3"))),
    "guns_of_boom": ("Guns of Boom", "games", [],
                     svg(c(17, 23, 11), p("M6 19v3q11-5 22 0v-3q-11-6-22 0Z", "M28 19l5-3", "M11 29q6 6 12 0", "M3 46q2-10 14-10t14 10", "M24 36l8-12"),
                         rot(-20, 38, 18, r(30, 11, 16, 6, 1), p("M32 17l-2 10h6l2-10", "M34 21q2 3 5 0")), dot(13, 22.5, 1.3), dot(21, 22.5, 1.3))),
    "star_wars_galaxy_of_heroes": ("Star Wars Galaxy of Heroes", "games", [],
                                   svg(p("M12 24C12 12 17 4 25 4s13 8 13 20", "M25 4v7", "M9 24h32", "M9 24l3 5h26l3-5", "M14 29l4 7v4l5 3h4l5-3v-4l4-7", "M15 19l8 2-1 4-7-2Z", "M35 19l-8 2 1 4 7-2Z", "M23 28h4l-2 3Z", "M21 36h8", "M22 34v5", "M25 34v5", "M28 34v5", "M2 24 10 8", "M1 27l3-1", "M6 46h38"))),
    "into_the_dead": ("Into the Dead", "games", [],
                      svg(c(24, 8, 4), p("M18 14h12l4 14-4 1v16h-5V33h-2v12h-5V29l-4-1Z", "M14 34 34 26", "M31 20q-3 5 6 8", "M17 29l-3 5"), c(24, 20, 2.2), dot(23, 19.5, .5), dot(25, 19.5, .5), c(6, 24, 3), c(42, 26, 3), p("M1 42q0-9 5-9t5 9", "M37 42q0-9 5-9t5 9", "M10 27l5 3", "M38 29l-4 2"), dot(5, 23.5, .6), dot(7.2, 23.5, .6), dot(41, 25.5, .6), dot(43.2, 25.5, .6))),
    "teen_patti_octro": ("Teen Patti", "games", ["Teen Patti Octro Poker Rummy"],
                         svg(rot(-20, 14, 32, r(4, 8, 13, 19, 1.5), p("M7 18l2-5 2 5", "M7.7 16.5h2.6")), rot(0, 14, 32, r(9, 5, 13, 19, 1.5), p("M12 15l2-5 2 5", "M12.7 13.5h2.6")), rot(20, 14, 32, r(14, 8, 13, 19, 1.5), p("M17 18l2-5 2 5", "M17.7 16.5h2.6")),
                           p("M30 8h11l-6 8c5 0 8 3 7 7s-6 6-12 3", "M5 46V35h4a3.5 3.5 0 0 1 0 7H5", "M22.3 38.7v7.3", "M27 35v8q0 3 3 3", "M25 38h5", "M34 35v8q0 3 3 3", "M32 38h5", "M40.5 38v8"), c(19, 42, 3.3), dot(40.5, 35, .8))),
    "plenty_of_fish": ("Plenty of Fish", "social", ["POF Dating"],
                       svg(p("M9 7h18c9 0 14 4 14 11s-5 11-14 11h-4v12h5v2H9v-2h5V9H9Z", "M23 9v18"), p("M13 20q4-3 7 0-3 3-7 0Z", "M20 20l3-2v4Z"), dot(15, 19.5, .8))),
    "dead_trigger": ("Dead Trigger", "games", [],
                     svg(c(9, 10, 3.2), c(23, 6, 3.2), c(37, 11, 3.2), p("M3 21q0-7 6-7t6 7", "M17 17q0-7 6-7t6 7", "M31 22q0-7 6-7t6 7"), dot(8, 9.5, .7), dot(10.2, 9.5, .7), dot(22, 5.5, .7), dot(24.2, 5.5, .7), dot(36, 10.5, .7), dot(38.2, 10.5, .7),
                         rot(40, 44, 44, r(18, 41, 26, 5, 1), r(26, 36, 8, 5, 1), p("M18 43.5h-5", "M22 46l-1 7h4l1-7", "M40 46l2 6h-4")), p("M16 29l-4-1 3-3-4-1 4-1-1-4 4 3 3-3 1 4 4 0-3 3"))),
    "design_home": ("Design Home", "games", ["Design Home House Makeover"],
                    svg(p("M16 27h28v16H16Z", "M6 12h30v15H6Z", "M4 10h34", "M14 12v15", "M22 12v15", "M30 12v15", "M24 27v16", "M32 27v16", "M2 43h44"), c(9, 38, 6), p("M6 36h2.5M6 36v4h2.5M6 38h2", "M10 40.5 11.5 36 13 40.5M10.5 39h2"))),
    "farm_heroes_super_saga": ("Farm Heroes Super Saga", "games", [],
                               svg(p("M10 16c0-8 6-12 14-12s14 4 14 12", "M8 18c4-3 28-3 32 0l-2 5H10Z", "M10 23c-2 6 0 16 14 16s16-10 14-16", "M24 4a3 3 0 1 1 .1 0"), c(18, 29, 4), c(30, 29, 4), dot(18, 30, 1.6), dot(30, 30, 1.6),
                                   p("M12 43h24", "M3 10l3 3m0-3-3 3", "M42 12l3 3m0-3-3 3", "M42 38l3 3m0-3-3 3"), c(24, 35, 1))),
    "magisto": ("Magisto", "media", ["Magisto Video Editor"],
                svg(p("M4 15v18l12-9Z", "M17 13h27v22H17Z"), c(32, 24, 4.8))),
    "logo_quiz": ("Logo Quiz", "games", [],
                  svg(r(4, 4, 40, 40), p("M24 4v40", "M4 24h20", "M9 21l1-6h10l1 6Z", "M11 15V7", "M14 15V5", "M17 15V6", "M20 15V8", "M30 44V23q0-5 4-7v-5h4v5q4 2 4 7v21Z", "M33 7h6v4h-6Z", "M30 27h12", "M30 38h12"), c(14, 35, 7), c(14, 35, 4.5), p("M11 32q3-2 6 0", "M11 38q3 2 6 0", "M14 31v8"))),
    "cut_the_rope_time_travel": ("Cut the Rope Time Travel", "games", [],
                                 svg(c(5, 5, 2.4), c(5, 13, 2.4), p("M7 6 17 12", "M7 12 17 6", "M20 9h3", "M26 9h3", "M32 9h3", "M37 2v11", "M3 28c0-6 4-8 10-9", "M3 28 1 22l7 2", "M9 22h12"),
                                     e(15, 36, 12, 10), c(20, 31, 4.5), dot(21, 30, 1.6), p("M5 40q9 7 19 0", "M13 41l1 3 2-3 2 3", "M18 8"), c(37, 24, 9), p("M37 24a2.5 2.5 0 1 1 2.5 2.5 5 5 0 1 1-6-6 8 8 0 0 1 10 2"))),
    "the_wolf": ("The Wolf", "games", ["The Wolf Animal Game MMORPG"],
                 svg(p("M7 22C6 14 8 8 9 5l9 6h12l9-6c1 3 3 9 2 17-1 9-8 18-17 18S8 31 7 22Z", "M10 28l-4 1", "M38 28l4 1", "M15 29c3-2 15-2 18 0l-3 8q-6 5-12 0Z", "M21 28h6l-3 4Z", "M18 33l1 3 2-3", "M27 33l1 3 2-3", "M23 35l1 2 1-2", "M15 17l5 3", "M33 17l-5 3", "M12 8l2 6", "M36 8l-2 6", "M9 36l-4 5", "M39 36l4 5"), dot(19, 22, 1.3), dot(29, 22, 1.3))),
    "zaycev_net": ("Zaycev.net", "media", ["Zaycev Net Music"],
                   svg(p("M8 30V13a4 4 0 0 1 8 0v17", "M32 30V13a4 4 0 0 1 8 0v17", "M16 30q8-3 16 0", "M8 30v16", "M40 30v16", "M23 31l-7 10h5l-4 7", "M6 42l-4-1", "M6 45l-4 1", "M42 42l4-1", "M42 45l4 1"), dot(18, 40, 1.4), dot(32, 40, 1.4), p("M25 43l2.5 2.5L30 43Z"))),
    "reverse_movie_fx": ("Reverse Movie FX", "media", ["Magic Video Reverse"],
                         svg(c(31, 7, 3.5), p("M31 11v15", "M31 14l6 9", "M31 14l-6 8", "M31 26l8 18", "M31 26l-7 18", "M3 20h8", "M2 26h10", "M4 32h7"), c(17, 12, 3.2), p("M17 16v13", "M17 18l5 8", "M17 18l-5 7", "M17 29l6 15", "M17 29l-6 15"))),
    "colorfy": ("Colorfy", "lifestyle", ["Colorfy Coloring Book"],
                svg(rot(-18, 12, 16, p("M2 4h16l6 3-6 3H2Z", "M18 4v6", "M2 12h16l6 3-6 3H2Z", "M18 12v6", "M2 20h16l6 3-6 3H2Z", "M18 20v6", "M2 28h16l6 3-6 3H2Z", "M18 28v6")),
                    c(35, 36, 10), c(35, 36, 6.5), c(35, 36, 2.5), p("M35 26v20", "M25 36h20", "M28 29l14 14", "M42 29 28 43"))),
}
