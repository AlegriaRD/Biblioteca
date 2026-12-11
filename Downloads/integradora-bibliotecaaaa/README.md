# Proyecto integrador: Biblioteca

Sistema de biblioteca con un bot de Telegram en Java y dos servicios en Spring Boot. Permite listar y buscar libros, consultar autores con sus libros, agregar libros y conocer la multa por día de cada sección.

## Datos de entrega

| Dato | Valor |
| --- | --- |
| Repositorio | `[URL_REPOSITORIO]` |
| Servicio principal | `[URL_PRINCIPAL]` |
| Servicio auxiliar | `[URL_AUXILIAR]` |
| Bot de Telegram | `@[TU_USERNAME_BOT]` |

> Completa los valores entre `[corchetes]` cuando tengas los servicios desplegados.

## Arquitectura

```mermaid
flowchart LR
    U[Usuario en Telegram] <--> B["Bot en Java (local)"]
    B -->|HTTP REST| P["Servicio principal: Spring Boot (nube)"]
    P -->|JPA| DB[("MySQL (nube)")]
    P -->|GET /multa| A["Servicio auxiliar: Spring Boot sin BD (nube)"]
```

| Carpeta | Qué es | Paquete | Dónde corre |
| --- | --- | --- | --- |
| `bot-telegram/` | Bot de Telegram (long polling) | `com.biblioteca.bot` | Local |
| `servicio-principal/` | API REST, JPA, MySQL y Basic Auth | `com.biblioteca.principal` | Nube |
| `servicio-auxiliar/` | Cálculo de multas, sin base de datos | `com.biblioteca.auxiliar` | Nube |

El bot solo habla con el servicio principal. El principal pregunta la multa al auxiliar y la incluye en cada libro.

Stack: Java 17, Spring Boot 3.3.5, MySQL, Maven.

## Multas por sección

| Sección | Multa por día | Fórmula de multa total | Ejemplo (3 días) |
| --- | --- | --- | --- |
| Infantil | $3 | `3 × diasAtraso` | $9 |
| Juvenil | $4 | `4 × diasAtraso` | $12 |
| General | $5 | `5 × diasAtraso` | $15 |
| Referencia | $10 | `10 × diasAtraso` | $30 |

Fórmula general: `multaTotal = multaPorDia × diasAtraso`.

- El nombre de la sección no distingue mayúsculas de minúsculas.
- `multaTotal` lo devuelve el servicio auxiliar. Los libros del servicio principal solo incluyen `multaPorDia`.

## API del servicio principal

| Método | Ruta | Acceso | Respuestas |
| --- | --- | --- | --- |
| GET | `/libros` | Público | 200 |
| GET | `/libros/{id}` | Público | 200, 404 si no existe |
| GET | `/autores` | Público | 200 (autores con sus libros) |
| GET | `/autores/{id}/libros` | Público | 200, 404 si el autor no existe |
| GET | `/salud` | Público | 200 |
| POST | `/libros` | Basic Auth | 201, 400, 401 |
| POST | `/autores` | Basic Auth | 201, 400, 401 |

Reglas:

- **Relación 1:N:** un autor tiene muchos libros y cada libro pertenece a un solo autor (`libros.autor_id`).
- **401:** el POST llega sin credenciales o con credenciales incorrectas.
- **400:** faltan datos, son inválidos, el JSON está mal formado o el `autorId` no existe.
- **201:** recurso creado; la respuesta trae la cabecera `Location`.
- **Fallback:** si el auxiliar no responde (3 s para conectar, 5 s para leer), el libro se devuelve igual, sin el campo `multaPorDia`. El bot muestra "no disponible por ahora".
- **Sección fuera de la tabla:** el libro se guarda, pero sale sin `multaPorDia`.

Cuerpo de `POST /libros` (`anio` es opcional):

```json
{ "titulo": "Rayuela", "seccion": "General", "autorId": 1, "anio": 1963 }
```

Respuesta 201:

```json
{ "id": 6, "titulo": "Rayuela", "seccion": "General", "anio": 1963,
  "autorId": 1, "autorNombre": "Gabriel García Márquez", "multaPorDia": 5 }
```

Cuerpo de `POST /autores` (`nacionalidad` es opcional):

```json
{ "nombre": "Julio Cortázar", "nacionalidad": "Argentina" }
```

En el primer arranque con la base vacía se cargan 4 autores y 5 libros de ejemplo.

## API del servicio auxiliar

| Método | Ruta | Respuesta |
| --- | --- | --- |
| GET | `/multa?seccion=Infantil&diasAtraso=3` | `{"seccion":"Infantil","diasAtraso":3,"multaPorDia":3,"multaTotal":9}` |
| GET | `/tarifas` | `{"Infantil":3,"Juvenil":4,"General":5,"Referencia":10}` |

`diasAtraso` vale 0 si se omite. Una sección desconocida o un número negativo devuelven 400.

## Variables de entorno

### Servicio principal

| Variable | Para qué sirve | Valor por defecto |
| --- | --- | --- |
| `DB_URL` | URL JDBC de MySQL, p. ej. `jdbc:mysql://HOST:PUERTO/NOMBRE_BD?sslMode=REQUIRED` | MySQL local, base `biblioteca` |
| `DB_USER` | Usuario de MySQL | `root` |
| `DB_PASS` | Contraseña de MySQL | vacío |
| `APP_USER` | Usuario del Basic Auth | ninguno (obligatorio) |
| `APP_PASS` | Contraseña del Basic Auth | ninguno (obligatorio) |
| `AUXILIAR_URL` | URL del servicio auxiliar, sin `/` al final | `http://localhost:8081` |
| `PORT` | Puerto; la nube lo asigna | `8080` |

### Servicio auxiliar

| Variable | Para qué sirve | Valor por defecto |
| --- | --- | --- |
| `PORT` | Puerto; la nube lo asigna | `8081` |

No usa base de datos ni autenticación.

### Bot

| Variable | Para qué sirve |
| --- | --- |
| `API_URL` | Opcional. Si existe, reemplaza el `api_url` de `credenciales.txt` |

## Credenciales de prueba (EJEMPLO)

| Usuario | Contraseña |
| --- | --- |
| `biblioteca` | `Biblioteca2026` |

Son solo para la revisión del proyecto. Deben coincidir en `APP_USER`/`APP_PASS` y en `credenciales.txt`. No reutilices esta contraseña en otro lugar.

## Archivos locales que NO se suben a GitHub

`token.txt` (token del bot) y `credenciales.txt` viven solo en tu computadora, dentro de `bot-telegram/`. Ya están en `.gitignore`. Antes de hacer push, confirma con `git status` que no aparecen.

Si alguna vez subes el token, revócalo en @BotFather: borrar el archivo no lo quita del historial.

## Correr el bot en macOS

1. Instala Java 17 y Maven con [Homebrew](https://brew.sh):
   ```bash
   brew install openjdk@17 maven
   export JAVA_HOME="$(brew --prefix openjdk@17)/libexec/openjdk.jdk/Contents/Home"
   mvn -version      # debe mostrar Java 17
   ```
2. Clona el repositorio:
   ```bash
   git clone [URL_REPOSITORIO] biblioteca
   cd biblioteca/bot-telegram
   ```
3. En Telegram abre **@BotFather**, envía `/newbot` y copia el token. Si ya tienes el bot, usa su token.
4. Crea los archivos locales:
   ```bash
   cp token.txt.example token.txt
   cp credenciales.txt.example credenciales.txt
   open -e token.txt          # deja solo el token
   open -e credenciales.txt
   ```
5. Deja `credenciales.txt` así:
   ```properties
   usuario=biblioteca
   password=Biblioteca2026
   api_url=[URL_PRINCIPAL]
   ```
6. Ejecuta desde `bot-telegram/`:
   ```bash
   mvn -q compile exec:java
   ```
7. Cuando aparezca `Bot iniciado`, abre `@[TU_USERNAME_BOT]` y envía `/start`. Para detenerlo, usa `Control + C`.

Para probar sin Telegram (no necesita `token.txt`):

```bash
mvn -q compile exec:java -Dexec.args="--consola"
```

### Comandos del bot

| Comando | Qué hace |
| --- | --- |
| `listar` | Lista los libros |
| `buscar <id>` | Muestra un libro |
| `autores` | Autores con sus libros |
| `agregar Título \| Sección \| autorId \| año` | Crea un libro (el año es opcional) |
| `ayuda` o `/start` | Muestra la ayuda |

Los comandos funcionan con o sin `/`.

## Correr los servicios en local (opcional)

Requiere MySQL local (`brew install mysql && brew services start mysql`).

```bash
# Terminal 1: auxiliar (puerto 8081)
cd servicio-auxiliar
mvn spring-boot:run

# Terminal 2: principal (puerto 8080)
cd servicio-principal
export DB_USER=root DB_PASS=tu_password_de_mysql
export APP_USER=biblioteca APP_PASS=Biblioteca2026
mvn spring-boot:run
```

En `credenciales.txt` usa `api_url=http://localhost:8080`.

## Despliegue en la nube (Render + MySQL)

1. Sube el repositorio a GitHub.
2. Crea una base MySQL en la nube y arma `DB_URL` con su host, puerto y nombre.
3. En Render crea dos *Web Service* con **Runtime: Docker**:
   - Primero el auxiliar, con *Root Directory* `servicio-auxiliar`.
   - Después el principal, con *Root Directory* `servicio-principal`, las variables de la tabla y `AUXILIAR_URL` = `[URL_AUXILIAR]`.
4. Verifica `[URL_PRINCIPAL]/libros` y `[URL_AUXILIAR]/tarifas`.

En planes gratuitos los servicios pueden dormirse. Abre las dos URL unos minutos antes de la revisión; si no, las primeras respuestas pueden tardar o salir sin multa.

## Pruebas con curl

```bash
URL=[URL_PRINCIPAL]
NUEVO='{"titulo":"Rayuela","seccion":"General","autorId":1,"anio":1963}'

curl -i $URL/libros                 # 200
curl -i $URL/libros/1               # 200
curl -i $URL/libros/9999            # 404
curl -i $URL/autores/1/libros       # 200
curl -i $URL/autores/9999/libros    # 404

curl -i -X POST $URL/libros -H "Content-Type: application/json" -d "$NUEVO"                              # 401
curl -i -X POST $URL/libros -H "Content-Type: application/json" -u biblioteca:mal -d "$NUEVO"            # 401
curl -i -X POST $URL/libros -H "Content-Type: application/json" -u biblioteca:Biblioteca2026 -d "$NUEVO" # 201
curl -i -X POST $URL/libros -H "Content-Type: application/json" -u biblioteca:Biblioteca2026 -d '{}'     # 400
```
