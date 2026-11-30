# Política de cifrado de credenciales de conexión

Estado: especificación de diseño (no implementada).
Fecha: 2026-11-30.

## 1. Objetivo y alcance

Este documento define cómo se protegerán las contraseñas guardadas en `conexiones.json` antes de implementar el cambio. Especifica el esquema criptográfico, el formato versionado del archivo, la migración de archivos existentes, la rotación y el comportamiento en modo portable.

Fuera de alcance: este documento no modifica código. No cambia `Conexion`, `RepositorioConexionesJSON` ni la interfaz; esos cambios se harán en issues posteriores.

Documentos relacionados: `docs/cifrado-passwords.md` (estado actual, sin cifrado), `docs/seguridad-conexiones.md` y `docs/persistencia.md`.

## 2. Estado actual

- `RepositorioConexionesJSON` lee y escribe un arreglo JSON de objetos `Conexion` con Jackson, sin número de versión.
- La clase `Conexion` tiene los campos `id`, `nombre`, `host`, `puerto`, `basedatos`, `usuario`, `password`, `tipoMotor`, `usarSSL` y `etiquetas`.
- El campo `password` se guarda en texto plano.
- El archivo se escribe directamente sobre `conexiones.json`, sin archivo temporal: una interrupción durante la escritura puede dejarlo incompleto.
- El archivo de ejemplo `examples/conexiones-ejemplo.json` usa nombres de campo distintos (`tipo`, `baseDatos`, `archivo`) a los atributos de `Conexion` (`tipoMotor`, `basedatos`); conviene revisarlo al implementar la migración.

## 3. Decisiones de diseño

| Tema | Decisión |
| --- | --- |
| Origen de la clave | Contraseña maestra elegida por el usuario; nunca se guarda en disco |
| Derivación de clave | `PBKDF2WithHmacSHA256`, 600 000 iteraciones, clave de 256 bits |
| Cifrado | `AES/GCM/NoPadding`, IV de 12 bytes, etiqueta de 128 bits |
| Aleatoriedad | Salt de 16 bytes e IV de 12 bytes nuevos por registro y por cada cifrado, con `SecureRandom` |
| Qué se cifra | Solo el campo `password` de cada conexión |
| Autenticación del registro | El `id` de la conexión se usa como dato asociado (AAD) |
| Formato | Objeto JSON con `version`, en lugar del arreglo actual |
| Bibliotecas | Solo la API estándar de Java 17 (`javax.crypto`, `java.security`); sin criptografía propia ni dependencias nuevas |

Alternativas descartadas:

- **Clave fija en el código o en un archivo junto a `conexiones.json`:** quien puede leer el archivo puede leer la clave; no protege nada.
- **Variable de entorno:** visible para otros procesos del mismo usuario y no viaja con el modo portable.
- **Almacén del sistema (DPAPI, Keychain, Secret Service):** ata los datos a un equipo y a un usuario, rompe el modo portable y requiere bibliotecas nativas fuera de la API estándar.
- **`KeyStore` PKCS12:** también necesita una contraseña; no aporta frente a este diseño y cambia el formato.
- **Cifrar el archivo completo en un bloque:** obligaría a pedir la contraseña maestra solo para listar las conexiones. Con el diseño por registro, el listado funciona sin ella.

## 4. Esquema criptográfico

### 4.1 Derivación de clave

Por cada registro se genera un salt aleatorio de 16 bytes y se deriva una clave AES de 256 bits con `PBKDF2WithHmacSHA256` a partir de la contraseña maestra. El número de iteraciones (600 000, valor recomendado por OWASP para PBKDF2-HMAC-SHA256) se guarda en cada registro para poder subirlo en el futuro.

Costo esperado: la derivación tarda del orden de cientos de milisegundos por registro en un equipo típico (estimación, a medir en la implementación). Por eso la contraseña de una conexión se descifra solo al abrirla, no al listar todas.

### 4.2 Cifrado

Se usa `AES/GCM/NoPadding` con un IV aleatorio de 12 bytes y una etiqueta de autenticación de 128 bits. GCM cifra y autentica: cualquier modificación del texto cifrado, del IV, del salt o del `id` hace que el descifrado falle.

Dato asociado (AAD): los bytes UTF-8 del texto `chuspadb:v2:` seguido del `id` de la conexión. Así, copiar el bloque cifrado de una conexión a otra falla la autenticación.

### 4.3 Qué se cifra

Se cifra solo `password`. El resto de campos (`nombre`, `host`, `puerto`, `basedatos`, `usuario`, `tipoMotor`, `usarSSL`, `etiquetas`) queda en claro para poder listar y filtrar conexiones sin pedir la contraseña maestra. Esto es un riesgo residual (sección 9).

Una contraseña nula o vacía no se cifra: el registro queda sin bloque cifrado.

### 4.4 Contraseña maestra

- Longitud mínima recomendada: 12 caracteres, sin reglas de composición obligatorias.
- No se guarda en disco ni se escribe en los logs.
- En memoria se maneja como `char[]` y se borra (`Arrays.fill`, `PBEKeySpec.clearPassword()`) cuando deja de ser necesaria.
- No hay recuperación: si se olvida, las contraseñas guardadas no se pueden descifrar y el usuario debe volver a ingresarlas. No existe clave de respaldo ni puerta trasera.
- Alternativa para quien no quiera contraseña maestra: la opción "No guardar contraseña", que la solicita al abrir cada conexión.

### 4.5 Referencia de uso de la API (ilustrativa)

```java
SecureRandom rng = new SecureRandom();
byte[] salt = new byte[16]; rng.nextBytes(salt);
byte[] iv = new byte[12];   rng.nextBytes(iv);

SecretKeyFactory f = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
PBEKeySpec spec = new PBEKeySpec(maestra, salt, 600_000, 256);
byte[] clave = f.generateSecret(spec).getEncoded();
spec.clearPassword();

Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
c.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(clave, "AES"), new GCMParameterSpec(128, iv));
c.updateAAD(("chuspadb:v2:" + id).getBytes(StandardCharsets.UTF_8));
byte[] datos = c.doFinal(password.getBytes(StandardCharsets.UTF_8));
Arrays.fill(clave, (byte) 0);
```

Al descifrar, un `AEADBadTagException` significa contraseña maestra incorrecta o datos alterados; la aplicación debe mostrar un mensaje genérico, sin detalles internos.

## 5. Formato versionado de `conexiones.json`

### 5.1 Versión 1 (legado)

Arreglo JSON de conexiones con `password` en texto plano. No tiene número de versión.

### 5.2 Versión 2

```json
{
  "version": 2,
  "conexiones": [
    {
      "id": "550e8400-e29b-41d4-a716-446655440000",
      "nombre": "MySQL local",
      "host": "localhost",
      "puerto": 3306,
      "basedatos": "chuspadb_demo",
      "usuario": "root",
      "tipoMotor": "MYSQL",
      "usarSSL": false,
      "etiquetas": [],
      "passwordCifrado": {
        "kdf": "PBKDF2WithHmacSHA256",
        "iteraciones": 600000,
        "cifrador": "AES/GCM/NoPadding",
        "salt": "BASE64",
        "iv": "BASE64",
        "datos": "BASE64"
      }
    }
  ]
}
```

### 5.3 Campos nuevos

| Campo | Descripción |
| --- | --- |
| `version` | Entero. `2` para este formato |
| `conexiones` | Lista de conexiones, con los mismos campos que la clase `Conexion` salvo `password` |
| `passwordCifrado.kdf` | Algoritmo de derivación |
| `passwordCifrado.iteraciones` | Iteraciones de PBKDF2 usadas en este registro |
| `passwordCifrado.cifrador` | Transformación de `Cipher` |
| `passwordCifrado.salt` | Salt de 16 bytes en Base64 |
| `passwordCifrado.iv` | IV de 12 bytes en Base64 |
| `passwordCifrado.datos` | Texto cifrado con la etiqueta GCM al final, en Base64 |

### 5.4 Reglas de lectura

1. Si el archivo es un arreglo JSON, es versión 1 y se debe migrar (sección 6).
2. Si es un objeto con `version` igual a 2, se lee normalmente.
3. Si `version` es mayor que la conocida, la aplicación debe fallar con un mensaje claro y **no sobrescribir** el archivo.
4. Un registro con `password` en claro dentro de un archivo versión 2 se acepta y se cifra en el siguiente guardado.

## 6. Migración desde archivos legados

1. Detectar el formato versión 1 al abrir el repositorio.
2. Pedir al usuario que defina la contraseña maestra, con confirmación. Si la rechaza, el archivo no se toca y se ofrece "No guardar contraseña".
3. Copiar el original a `conexiones.json.bak` con permisos restringidos.
4. Construir el contenido versión 2 y escribirlo en `conexiones.json.tmp`, en el mismo directorio, forzando la escritura a disco.
5. Verificar leyendo el archivo temporal: descifrar todos los registros y comparar con los originales.
6. Reemplazar el archivo con `Files.move(tmp, destino, ATOMIC_MOVE, REPLACE_EXISTING)`.
7. Avisar al usuario que `conexiones.json.bak` contiene contraseñas en texto plano y debe eliminarse tras comprobar que todo funciona.
8. Si cualquier paso falla antes del reemplazo, el archivo original queda intacto.

La migración debe ser idempotente: ejecutarla sobre un archivo versión 2 no cambia nada. Después de migrar no hay vuelta atrás a versiones anteriores de ChuspaDB, que no entenderán el nuevo formato.

En Linux y macOS se aplican permisos `600` al archivo y a las copias (`PosixFilePermissions`). En Windows se depende de los permisos del perfil de usuario.

## 7. Rotación

- **Cambio de contraseña maestra:** exige la contraseña actual. Se descifran todos los registros y se vuelven a cifrar con la nueva, con salt e IV nuevos. Se escribe con el mismo procedimiento atómico de la sección 6.
- **Aumento de iteraciones:** al descifrar un registro con `iteraciones` menor que el valor vigente, se vuelve a cifrar en el siguiente guardado.
- **IV:** nunca se reutiliza; se genera uno nuevo en cada cifrado. Como también cambia el salt, la clave derivada es distinta en cada cifrado.
- **Cambio de contraseña de una base de datos:** se guarda como un cifrado nuevo del registro.

## 8. Modo portable

Con `portable.flag` junto al `.jar`, `conexiones.json` se guarda junto al ejecutable (`ConfiguracionApp`). Estrategia:

- Mismo formato y mismo código de cifrado que el modo normal; el modo portable no cambia el esquema.
- La clave depende solo de la contraseña maestra, así que el archivo se puede copiar a otro equipo y abrirse con la misma contraseña.
- No se ofrece "recordar contraseña maestra" en modo portable, y nunca se guarda en la carpeta portable.
- Los sistemas de archivos FAT y exFAT, habituales en memorias USB, no soportan permisos POSIX: el cifrado es la única protección.
- `conexiones.json.bak` de la migración no debe quedar en la memoria USB tras confirmar el resultado.

## 9. Riesgos residuales

| Riesgo | Detalle |
| --- | --- |
| Metadatos en claro | `host`, `usuario`, `basedatos` y etiquetas quedan visibles |
| Contraseña maestra débil | Permite ataques de fuerza bruta fuera de línea; 600 000 iteraciones lo encarecen pero no lo eliminan |
| Memoria | La contraseña maestra se mantiene en memoria durante la sesión y `Conexion.password` es un `String` que no se puede borrar |
| Copias en texto plano | `conexiones.json.bak`, copias del sistema operativo, historial de versiones y discos SSD pueden conservar contraseñas antiguas |
| Pérdida de la contraseña maestra | No hay recuperación |
| Sin vuelta atrás | Versiones anteriores de ChuspaDB no leen el formato nuevo |
| Reversión de archivo | GCM autentica cada registro, pero no detecta que se borren registros o se restaure una versión anterior del archivo |
| Malware y keyloggers | Con acceso a la sesión del usuario pueden capturar la contraseña maestra |
| Tránsito a la base de datos | El cifrado local no protege la conexión a la base; para eso existe `usarSSL` |

## 10. Casos de prueba de verificación

| ID | Caso | Resultado esperado |
| --- | --- | --- |
| C1 | Cifrar y descifrar una contraseña (incluye vacía, con acentos y de 1000 caracteres) | Se recupera el valor original |
| C2 | Cifrar dos veces la misma contraseña | Salt, IV y datos distintos |
| C3 | Descifrar con contraseña maestra incorrecta | Error controlado, sin revelar datos |
| C4 | Alterar un byte de `datos`, `iv` o `salt` | Falla la autenticación |
| C5 | Copiar `passwordCifrado` a otro registro con otro `id` | Falla la autenticación (AAD) |
| C6 | Migrar un archivo versión 1 | Todos los campos se conservan y las contraseñas descifradas coinciden |
| C7 | Buscar texto en claro en el archivo migrado | No aparece ninguna contraseña original |
| C8 | Interrumpir la migración antes del reemplazo | El archivo original queda intacto |
| C9 | Migrar un archivo ya versión 2 | No cambia nada |
| C10 | Archivo versión 2 con un registro en claro | Se acepta y se cifra al guardar |
| C11 | Cambiar la contraseña maestra | Solo la nueva funciona; salt e IV cambian |
| C12 | Registro con menos iteraciones que el valor vigente | Se vuelve a cifrar con el valor vigente |
| C13 | `version` mayor que la conocida | Error claro y archivo sin modificar |
| C14 | Contraseña nula o vacía | No se genera bloque cifrado |
| C15 | Modo portable: copiar la carpeta a otra ruta | Se abre con la misma contraseña maestra |
| C16 | Permisos del archivo en Linux o macOS | `600` |
| C17 | Ejecutar con nivel DEBUG y revisar los logs | No aparecen contraseñas ni la clave maestra |

## 11. Siguientes pasos

1. Crear el servicio de cifrado con pruebas unitarias para C1 a C5.
2. Adaptar `RepositorioConexionesJSON` al formato versión 2 y la lectura de la versión 1.
3. Implementar la migración atómica y las pruebas C6 a C10.
4. Agregar la solicitud de contraseña maestra y la opción "No guardar contraseña" en la interfaz.
5. Actualizar `docs/cifrado-passwords.md` y `docs/seguridad-conexiones.md` cuando el cifrado exista.

## 12. Referencias

- RFC 8018: PKCS #5, especificación de PBKDF2.
- NIST SP 800-38D: modo GCM.
- OWASP Password Storage Cheat Sheet: parámetros recomendados para PBKDF2.
- Documentación de Java 17: `javax.crypto.Cipher`, `SecretKeyFactory` y `GCMParameterSpec`.
