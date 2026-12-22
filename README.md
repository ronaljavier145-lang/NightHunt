<div align="center">

# 🎯 NightHunt

**Cabezas escondidas por el mapa, con premios por cantidad.**

🆓 **100 % gratis (Free).**

![Paper](https://img.shields.io/badge/Paper-1.21%2B-f59e0b?style=flat-square)
![Java](https://img.shields.io/badge/Java-21%2B-ef4444?style=flat-square)
![Version](https://img.shields.io/badge/versi%C3%B3n-1.2.0-22c55e?style=flat-square)
![Precio](https://img.shields.io/badge/precio-GRATIS%20%7C%20FREE-a855f7?style=flat-square)

</div>

---

## ✨ ¿Qué es?

Tu staff pone cabezas por el mapa. Los jugadores las buscan y les hacen clic. NightHunt cuenta cuántas lleva cada uno y, al llegar a 10, 20 o los números que quieras, ejecuta el premio que tú decidas: rango, monedas, llaves, lo que sea.

## 📸 Así se ve

<div align="center">

![Cabezas con distintos temas](imagenes/nighthunt-cabezas.png)

*Una cabeza de cada tema: regalo, calavera y cofre.*

![Cabeza encontrada](imagenes/nighthunt-encontrada.png)

*Al encontrar una cabeza sale el título, el progreso y la barra.*

</div>

## 🚀 Características

- 🔎 Cada cabeza se encuentra **una sola vez por jugador**
- 🏆 Premios por cantidad, con **comandos de consola** (`{player}` y `{count}`)
- 📊 Título, barra de progreso, sonido y partículas al encontrar una cabeza
- 🎨 **Temas de cabezas**: clásico, navidad, halloween, monstruos y granja. Crea los tuyos
- 🔄 Cambia una cabeza ya puesta, o todas de golpe, sin perder el progreso
- 🛡️ Las cabezas no se rompen con golpes, explosiones ni pistones
- 📈 Ranking y progreso por comando
- 🧩 **PlaceholderAPI**: usa el progreso en el TAB, scoreboard o menús
- 💾 El progreso se guarda al reiniciar

## 📦 Instalación

1. Descarga el `.jar` desde [Releases](../../releases)
2. Ponlo en la carpeta `plugins` de tu servidor
3. Reinicia el servidor

Requiere **Paper 1.21 o superior** y **Java 21 o superior**. PlaceholderAPI es opcional.

## 💬 Comandos

Alias: `/hunt` y `/nhunt`

| Comando | Qué hace | Permiso |
|---|---|---|
| `/hunt progress [jugador]` | Cuántas cabezas lleva | `nighthunt.use` |
| `/hunt top` | Ranking de los 10 primeros | `nighthunt.use` |
| `/hunt place [tema] [número]` | Pone una cabeza donde miras | `nighthunt.admin` |
| `/hunt skin [id] [tema] [número]` | Cambia una cabeza ya puesta | `nighthunt.admin` |
| `/hunt theme [tema]` | Cambia todas las cabezas a un tema | `nighthunt.admin` |
| `/hunt themes` | Lista los temas | `nighthunt.admin` |
| `/hunt remove` | Quita la cabeza que miras | `nighthunt.admin` |
| `/hunt list` | Lista las cabezas (clic para ir) | `nighthunt.admin` |
| `/hunt tp [id]` | Te lleva a una cabeza | `nighthunt.admin` |
| `/hunt reset [jugador]` | Borra el progreso de un jugador | `nighthunt.admin` |
| `/hunt reload` | Recarga la configuración | `nighthunt.admin` |

## 🏆 Premios

En `config.yml`, cada número es la cantidad de cabezas que activa el premio:

```yaml
rewards:
  "10":
    message: "<gold>✦ <yellow>¡Llegaste a <white><count></white> cabezas!"
    broadcast: "<prefix> <white><player></white> <gray>ya encontró <gold><count></gold> cabezas."
    commands:
      - "give {player} diamond 5"
      - "lp user {player} parent add vip"
```

Con `each-head` puedes ejecutar comandos con **cada** cabeza encontrada.

## 🎨 Temas

```yaml
default-theme: clasico
themes:
  navidad:
    - "http://textures.minecraft.net/texture/..."
```

Pon una cabeza de un tema con `/hunt place navidad`, o cambia todas con `/hunt theme navidad`.

## 🧩 Placeholders

| Placeholder | Valor |
|---|---|
| `%nighthunt_found%` | Cabezas que lleva el jugador |
| `%nighthunt_total%` | Cabezas puestas en el mapa |
| `%nighthunt_missing%` | Las que le faltan |
| `%nighthunt_percent%` | Porcentaje, de 0 a 100 |
| `%nighthunt_bar%` | Barra de progreso |
| `%nighthunt_next%` | Cantidad del siguiente premio |
| `%nighthunt_next_missing%` | Cuántas faltan para ese premio |
| `%nighthunt_done%` | `true` si las encontró todas |
| `%nighthunt_top_1_name%` | Nombre del primero del ranking (cambia el 1 por 2, 3...) |
| `%nighthunt_top_1_found%` | Cabezas del primero del ranking |

## 🔨 Compilar

```
mvn package
```

El `.jar` queda en `target/`.

---

<div align="center">

Hecho por **NightFox** · Free · Gratis para todos

</div>
