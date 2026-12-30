"""Original line art for popular apps that no upstream icon set covers yet.

Drawn for this pack in the Arcticons manner: a 48 box, line width 1, round caps and joins, almost no fills. Each
drawing simplifies the app's mark to one idea and copies nobody's artwork. The generator puts them on its tile like any
other icon, and their source is `original`. The launcher components live in data/component_overrides.tsv.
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


def cat_face():
    return svg(p("M10 20 11 8l9 5a17 17 0 0 1 8 0l9-5 1 12c2 3 2 6 1 9-2 6-8 10-15 10S11 35 9 29c-1-3-1-6 1-9Z",
                 "M22 29h4l-2 2Z", "M24 31v2", "M20 34q4 3 8 0", "M6 28h6", "M6 32l6-1", "M42 28h-6", "M42 32l-6-1"),
               dot(18, 24, 1.3), dot(30, 24, 1.3))


def helicopter_side(window):
    return svg(e(22, 26, 10, 6.5), p("M31 25h11", "M42 19v10", "M7 15h31", "M23 15v5", "M13 36h21", "M17 32v4", "M29 32v4"), window)


# drawable: (title, category, search aliases, art)
APPS = {
    "flipboard_briefing": ("Briefing", "news", ["Flipboard Briefing"],
                           svg(r(6, 6, 36, 36, 4), p("M15 15H33V21H21V25H30V31H21V35H15Z"))),
    "lords_mobile": ("Lords Mobile", "games", [],
                     svg(p("M12 40V14h5v4h4v-4h6v4h4v-4h5v26Z", "M20 40V31a4 4 0 0 1 8 0v9", "M24 14V6l6 2-6 2", "M16 24h3", "M29 24h3"))),
    "mixerbox_music_player": ("MixerBox Music Player", "media", ["Music Player MP3"],
                              svg(c(24, 24, 17), p("M21 31V17l9-2v13"), c(18.5, 31, 2.5), c(27.5, 28, 2.5))),
    "abs_workout_fat_burning": ("Abs Workout", "health", ["Lose Belly Fat"],
                                svg(p("M14 7h20l-2 8v18l-2 9H18l-2-9V15Z", "M24 12v28", "M17 19h14", "M17 26h14", "M17 33h14"))),
    "aaj_tak": ("Aaj Tak", "news", ["Hindi News", "India Today"],
                svg(r(6, 8, 36, 26, 3), c(24, 17, 4), p("M16 28a8 8 0 0 1 16 0", "M18 40h12", "M24 34v6"), dot(11, 13, 1.3))),
    "gunship_strike_3d": ("Gunship Strike 3D", "games", [],
                          helicopter_side(p("M15 25a7 5 0 0 1 7-5"))),
    "gunship_battle": ("Gunship Battle", "games", ["Gunship Battle Helicopter 3D"],
                       svg(p("M6 14h36", "M26 14v7", "M9 30 17 22H33L37 25H43L42 30 34 35H16Z", "M20 35 18 40h10l-2-5", "M23 22v13"))),
    "real_bike_racing": ("Real Bike Racing", "games", [],
                         svg(p("M8 30a16 16 0 0 1 32 0v5H8Z", "M24 30h16", "M12 37h24"), p("M30 22l6 .5"))),
    "racing_moto": ("Racing Moto", "games", [],
                    svg(c(11, 33, 6), c(37, 33, 6), p("M11 33l6-9h14l6 9", "M16 24l3-5h10l3 5", "M33 19l3-3h5", "M20 24h9", "M4 22h8", "M6 27h6"))),
    "palco_mp3": ("Palco MP3", "media", [],
                  svg(r(19, 6, 10, 18, 5), p("M14 20a10 10 0 0 0 20 0", "M24 30v10", "M17 40h14", "M19 14h10"))),
    "talking_ginger": ("Talking Ginger", "games", ["Talking Ginger 2"], cat_face()),
    "world_cricket_championship_2": ("World Cricket Championship 2", "games", ["WCC2"],
                                     svg(p("M34 5l9 9-19 19-9-9Z", "M15 24l-7 11", "M27 16l5 5"), c(12, 14, 5), p("M8 11q4 3 8 6"))),
    "marvel_future_fight": ("Marvel Future Fight", "games", [],
                            svg(p("M24 5l15 5v12c0 10-7 16-15 20C16 38 9 32 9 22V10Z", star(24, 22, 9, 4)))),
    "dead_trigger_2": ("Dead Trigger 2", "games", [],
                       svg(p("M10 28C6 14 14 6 24 6s18 8 14 22l-5 3v7H15v-7Z"), c(18, 22, 3.5), c(30, 22, 3.5), p("M24 27l-2 4h4Z", "M19 38v-4", "M24 38v-4", "M29 38v-4"))),
    "picsa_photo_collage": ("Picsa Photo Collage", "photo", ["Photo Editor Collage"],
                            svg(r(6, 6, 17, 36, 2), r(25, 6, 17, 16, 2), r(25, 26, 17, 16, 2), p("M8 34l6-7 5 5"))),
    "collage_maker_lyrebird": ("Photo Collage Maker", "photo", ["Collage Maker Editor"],
                               svg(r(6, 10, 24, 24, 2), r(18, 16, 24, 24, 2), p("M20 36l7-8 5 5 4-4 6 7"), c(26, 22, 2))),
    "dual_space": ("Dual Space", "tools", ["Multiple Accounts"],
                   svg(r(6, 10, 18, 28, 3), r(24, 10, 18, 28, 3), p("M10 16h6", "M32 16h6", "M13 33h4", "M31 33h4"))),
    "pet_rescue_saga": ("Pet Rescue Saga", "games", [],
                        svg(c(24, 26, 13), p("M12 18C6 16 4 24 6 30c3 1 6-1 7-3", "M36 18c6-2 8 6 6 12-3 1-6-1-7-3", "M22 29h4l-2 3Z", "M24 32q-3 4-6 1", "M24 32q3 4 6 1"),
                           dot(19, 24, 1.3), dot(29, 24, 1.3))),
    "candy_crush_jelly_saga": ("Candy Crush Jelly Saga", "games", [],
                               svg(e(24, 24, 10, 8), p("M14 24 6 19v10Z", "M34 24l8-5v10Z", "M18 21q6-3 12 0"))),
    "go_sms_pro": ("GO SMS Pro", "messaging", [],
                   svg(p("M7 11h34v22H25l-9 8v-8H7Z", "M14 18h20", "M14 25h12"))),
    "helix_jump": ("Helix Jump", "games", [],
                   svg(c(24, 9, 4), e(24, 20, 14, 3), e(24, 29, 14, 3), e(24, 38, 14, 3), p("M24 13v5", "M24 32v3"))),
    "piano_music_keyboard_tiles": ("Piano Music Keyboard & Tiles", "games", ["Piano Tiles"],
                                   svg(r(6, 8, 36, 32, 3), p("M15 24v16", "M24 24v16", "M33 24v16"), r(12, 8, 6, 16, 1), r(30, 8, 6, 16, 1))),
    "my_little_pony_magic_princess": ("My Little Pony Magic Princess", "games", [],
                                      svg(c(24, 29, 11), p("M24 4l-4 14h8Z", "M16 21l-2-6 6 3", "M32 21l2-6-6 3", "M13 31c-3 4-3 8 0 10", "M35 31c3 4 3 8 0 10", "M21 36q3 2 6 0"),
                                          dot(20, 29, 1.3), dot(28, 29, 1.3))),
    "gangstar_vegas": ("Gangstar Vegas", "games", [],
                       svg(r(7, 18, 20, 20, 3), r(26, 7, 16, 16, 3), dot(12, 23), dot(17, 28), dot(22, 33), dot(31, 12), dot(37, 18))),
    "youcam_makeup": ("YouCam Makeup", "photo", [],
                      svg(r(18, 28, 12, 14, 1), r(19, 22, 10, 6), p("M20 22V14l8-6v14", "M18 35h12"))),
    "color_bump_3d": ("Color Bump 3D", "games", [],
                      svg(c(24, 24, 16), p("M10 20q14 8 28 0", "M12 31q12-8 24 0"), c(12, 38, 3), c(37, 8, 2.5))),
    "puffin_browser": ("Puffin Browser", "tools", ["Puffin Flash Browser"],
                       svg(p("M9 24c0-9 7-14 15-14s14 6 14 14-6 14-14 14S9 33 9 24Z", "M32 20h10l-2 6-8 3Z", "M24 12q4 1 6 5"), dot(22, 22, 1.4))),
    "robbery_bob": ("Robbery Bob", "games", ["Robbery Bob 2 Double Trouble"],
                    svg(p("M11 18c1-8 7-12 13-12s12 4 13 12Z", "M8 20h32", "M12 20v14c0 5 6 8 12 8s12-3 12-8V20"), r(13, 25, 22, 6, 3), dot(19, 28, 1.3), dot(29, 28, 1.3))),
    "roll_the_ball": ("Roll the Ball", "games", [],
                      svg(r(6, 6, 36, 36, 3), p("M18 6v36", "M30 6v36", "M6 18h36", "M6 30h36"), c(24, 24, 4), p("M24 28q0 6-6 6"))),
    "pregnancy_plus": ("Pregnancy+", "health", ["Pregnancy Tracker"],
                       svg(p("M24 40S8 30 8 19c0-5 4-8 8-8 3 0 6 2 8 5 2-3 5-5 8-5 4 0 8 3 8 8 0 11-16 21-16 21Z",
                             "M24 32s-5-3-5-7c0-2 1-3 3-3 1 0 2 1 2 2 0-1 1-2 2-2 2 0 3 1 3 3 0 4-5 7-5 7Z"))),
    "osm_soccer_manager": ("OSM Soccer Manager", "games", ["Online Soccer Manager"],
                           svg(c(24, 24, 17), p("M24 17l6 4-2 7h-8l-2-7Z", "M24 17V7", "M30 21l9-3", "M28 28l5 8", "M20 28l-5 8", "M18 21l-9-3"))),
    "vlogger_go_viral": ("Vlogger Go Viral", "games", [],
                         svg(r(6, 14, 26, 20, 3), p("M32 21l10-5v16l-10-5"), c(14, 24, 4), p("M12 9h4"))),
    "clash_of_kings": ("Clash of Kings", "games", [],
                       svg(p("M8 34V16l8 8 8-12 8 12 8-8v18Z", "M8 38h32"), c(8, 14, 1.2), c(24, 9, 1.2), c(40, 14, 1.2))),
    "dhani": ("Dhani", "finance", ["Indiabulls Dhani"],
              svg(c(24, 24, 18), p("M17 14h14", "M17 20h14", "M17 14c8 0 11 4 10 9s-6 7-12 7l10 10"))),
    "candy_crush_friends_saga": ("Candy Crush Friends Saga", "games", [],
                                 svg(c(24, 18, 11), p("M24 18a2 2 0 1 1 2 2 5 5 0 1 1-6-6", "M24 29v14"))),
    "guns_of_boom": ("Guns of Boom", "games", [],
                     svg(c(24, 24, 14), c(24, 24, 5), p("M24 5v10", "M24 33v10", "M5 24h10", "M33 24h10"))),
    "star_wars_galaxy_of_heroes": ("Star Wars Galaxy of Heroes", "games", [],
                                   svg(p("M9 9l30 30", "M39 9 9 39", "M6 6l6 2-4 4Z", "M42 6l-6 2 4 4Z", "M6 42l2-6 4 4Z", "M42 42l-2-6-4 4Z"), c(24, 24, 3))),
    "into_the_dead": ("Into the Dead", "games", [],
                      svg(p("M14 40V26l-2-8c0-2 3-3 4-1l2 5V13c0-2 4-2 4 0v10-12c0-2 4-2 4 0v12-9c0-2 4-2 4 0v12-5c0-2 4-2 4 0l-1 14c0 5-3 8-6 9v6"))),
    "teen_patti_octro": ("Teen Patti", "games", ["Teen Patti Octro Poker Rummy"],
                         svg(rot(-14, 24, 42, r(10, 8, 18, 26, 2)), rot(14, 24, 42, r(20, 8, 18, 26, 2)), p("M29 17c-2-3-5-1-5 1 0 2 5 6 5 6s5-4 5-6c0-2-3-4-5-1Z"))),
    "plenty_of_fish": ("Plenty of Fish", "social", ["POF Dating"],
                       svg(p("M6 24c8-10 20-10 28 0-8 10-20 10-28 0Z", "M34 24l8-7v14Z", "M20 18q4 6 0 12"), dot(13, 22, 1.3))),
    "dead_trigger": ("Dead Trigger", "games", [],
                     svg(c(24, 24, 16), p("M20 20l4 3 4-3", "M17 31h14", "M20 28v6", "M24 28v6", "M28 28v6"), dot(17, 21, 1.5), dot(31, 21, 1.5))),
    "design_home": ("Design Home", "games", ["Design Home House Makeover"],
                    svg(p("M7 22 24 8l17 14v18H7Z", "M20 40V30h8v10", "M12 28h4v4h-4Z", "M32 28h4v4h-4Z", "M24 17c-1-2-4-1-4 1s4 4 4 4 4-2 4-4-3-3-4-1Z"))),
    "farm_heroes_super_saga": ("Farm Heroes Super Saga", "games", [],
                               svg(p("M6 22 14 10h20l8 12", "M10 22v18h28V22", "M17 40V27h14v13", "M17 27l14 13", "M31 27 17 40"))),
    "magisto": ("Magisto", "media", ["Magisto Video Editor"],
                svg(p("M8 40 28 20", "M26 18l4 4", star(35, 12, 6, 2.5), "M14 12v6", "M11 15h6"))),
    "logo_quiz": ("Logo Quiz", "games", [],
                  svg(r(6, 6, 36, 36, 6), p("M18 19c0-4 3-6 6-6s6 2 6 5c0 4-6 5-6 9"), c(24, 35, 1))),
    "cut_the_rope_time_travel": ("Cut the Rope Time Travel", "games", [],
                                 svg(c(24, 29, 13), p("M24 29v-8", "M24 29l6 3", "M24 16V4", "M20 4h8", "M13 17 9 13", "M35 17l4-4"))),
    "the_wolf": ("The Wolf", "games", ["The Wolf Animal Game MMORPG"],
                 svg(p("M9 10l9 7h12l9-7 2 14c0 8-6 16-17 18C13 40 7 32 7 24Z", "M16 25l4 1", "M32 25l-4 1", "M22 34h4l-2 3Z", "M24 37v2"))),
    "zaycev_net": ("Zaycev.net", "media", ["Zaycev Net Music"],
                   svg(p("M9 28v-4a15 15 0 0 1 30 0v4"), r(7, 26, 7, 12, 3), r(34, 26, 7, 12, 3))),
    "reverse_movie_fx": ("Reverse Movie FX", "media", ["Magic Video Reverse"],
                         svg(c(24, 24, 18), p("M22 16l-12 8 12 8Z", "M38 16l-12 8 12 8Z"))),
    "colorfy": ("Colorfy", "lifestyle", ["Colorfy Coloring Book"],
                svg(p("M24 6C13 6 6 14 6 23c0 8 6 12 11 12 3 0 3-3 3-5 0-3 2-4 4-4h6c6 0 12-3 12-8C42 11 34 6 24 6Z"), c(15, 20, 2.5), c(22, 13, 2.5), c(31, 14, 2.5), c(35, 22, 2.5))),
}
