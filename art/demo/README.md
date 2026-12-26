# Demo exhibit images

Screenshots of the Nerospace exhibit in Neroland Core's Nero Mods Demo world (**Singleplayer → Nero Mods Demo**).

```
./gradlew :fabric:26.4.1:captureDemo
```

A **local**, opt-in task: it opens a Minecraft window, picks the demo world from the menu, creates it, walks every stop and
every outpost, and saves one 1920x1080 screenshot per stop to `build/demo-capture/`. Copy the ones to keep here as
`nerospace_demo_<slug>.png`. No other task depends on it, its code is in the Fabric 26.4.1 test source set (not in the
released jar), and crash reporting is off for the run.

The shots are written in `DemoWorldClientGameTest`: each `pinFor` line names a camera position and the point it looks at. The
images contain no player names, chat or other player data.
