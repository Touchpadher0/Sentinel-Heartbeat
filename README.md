# Sentinel Heartbeat

A RuneLite plugin for killing Vyrewatch Sentinels. It only runs inside Darkmeyer, and only while you wield a weapon that can hurt sentinels or have hit one in the last 5 minutes, so it stays out of the way while pickpocketing vyres.

- **Low prayer heartbeat:** the screen pulses when prayer drops below a number you set (default 15)
- **Session panel:** kills, kills/hr, gp, gp/hr, blood shards and time. GP counts everything you pick up in Darkmeyer, including other players' drops. A setting switches it to what your own kills drop, picked up or not. Supplies are not subtracted. The timer pauses when you stop fighting. Shift + right-click the panel to reset it
- **Blood shard alerts:** window notification, Armadyl crossbow special attack sound and screen flash, each with its own toggle
- **Valuable drops:** short flash and item name for any drop or stack worth more than an amount you set (default 3,000 gp)
- **Shard odds:** lifetime kills, kills since your last shard and your chance of having had one by now (1/1,500 per kill). Starts from your Loot Tracker count
- **Repot reminder:** flash, notification and panel line when your attack, strength, ranged or magic boost wears off
- **Vyre gear warning:** shows when you are wearing a full vyre noble set, or when you are not, or never

## Run it

1. Install IntelliJ IDEA Community and a Java 11 JDK.
2. Open this folder in IntelliJ and let Gradle finish loading.
3. In the Gradle panel, run Tasks > other > run. Or from a terminal: `./gradlew run` (`gradlew.bat run` on Windows).
4. RuneLite opens in developer mode with the plugin loaded. Search "Sentinel Heartbeat" in the plugin list.

Jagex accounts need one extra step to log in to a development client:
https://github.com/runelite/runelite/wiki/Using-Jagex-Accounts
