# Glance merkt sich die Widget-Klassen über ihren Namen. Damit die Namen nach einem Update
# gleich bleiben und Widgets nicht das falsche Aussehen bekommen, werden sie nicht verkürzt.
-keepnames class * extends androidx.glance.appwidget.GlanceAppWidget

# Bouncy Castle (nur Argon2id wird genutzt): Teile der Bibliothek verweisen auf Java-Klassen,
# die es auf Android nicht gibt. Sie werden nie aufgerufen.
-dontwarn javax.naming.**
