#!/usr/bin/env python3
"""Pipeline ETL de validación de calidad para archivos CSV y JSON.

Valida, antes de importar datos con ``ImportadorCSV`` o ``ImportadorJSON``,
que el archivo esté codificado en UTF-8, que las filas tengan las columnas
esperadas, que las columnas requeridas no contengan valores nulos y que la
columna clave no tenga duplicados. Genera un reporte JSON/Markdown y,
opcionalmente, un archivo limpio con las filas que pasaron todas las reglas.

Uso:
    python3 data/analysis/pipeline_etl_validacion.py ARCHIVO --pk id

Solo utiliza la librería estándar de Python.
"""

from __future__ import annotations

import argparse
import csv
import io
import json
import sys
from pathlib import Path
from typing import Any, Dict, List, Optional, Sequence, Tuple

# Delimitadores que se intentan detectar automáticamente en archivos CSV.
DELIMITADORES_AUTODETECTABLES: Tuple[str, ...] = (",", ";", "\t", "|")

# Nombres internos de las reglas y su descripción para los reportes.
REGLAS: Dict[str, str] = {
    "columnas_desalineadas": "Columnas desalineadas",
    "nulos_en_requeridas": "Valores nulos en columnas requeridas",
    "duplicados_pk": "Duplicados en columna clave",
    "codificacion_utf8": "Problemas de codificación UTF-8",
}

MAPEO_TIPOS: Dict[str, str] = {
    "desalineada": "columnas_desalineadas",
    "nulo_requerido": "nulos_en_requeridas",
    "duplicado_pk": "duplicados_pk",
}


class ErrorPipeline(Exception):
    """Error fatal que impide continuar con la validación."""


def crear_parser() -> argparse.ArgumentParser:
    """Construye el parser de argumentos del pipeline."""
    parser = argparse.ArgumentParser(
        prog="pipeline_etl_validacion.py",
        description=(
            "Valida la calidad de un archivo CSV o JSON antes de importarlo "
            "con ChuspaDB. Detecta columnas desalineadas, valores nulos en "
            "columnas requeridas, duplicados en la columna clave y problemas "
            "de codificación UTF-8."
        ),
        formatter_class=argparse.RawDescriptionHelpFormatter,
        epilog=(
            "Ejemplos:\n"
            "  python3 data/analysis/pipeline_etl_validacion.py datos.csv --pk id\n"
            "  python3 data/analysis/pipeline_etl_validacion.py datos.csv --pk id \\\n"
            "      --required id,nombre --out-clean datos_limpios.csv\n"
            "  python3 data/analysis/pipeline_etl_validacion.py datos.json --pk id \\\n"
            "      --report-json reporte.json --report-md reporte.md\n"
        ),
    )
    parser.add_argument(
        "archivo",
        help="Archivo CSV o JSON que se desea validar.",
    )
    parser.add_argument(
        "--pk",
        action="append",
        default=[],
        metavar="COLUMNA",
        help=(
            "Columna clave para detectar duplicados. Puede repetirse o indicar "
            "varias columnas separadas por comas. Si se omite, no se buscan "
            "duplicados."
        ),
    )
    parser.add_argument(
        "--required",
        default=None,
        metavar="COLUMNAS",
        help=(
            "Columnas obligatorias separadas por comas. Por defecto se exigen "
            "todas las columnas del archivo. La columna clave siempre se "
            "considera obligatoria."
        ),
    )
    parser.add_argument(
        "--delimiter",
        type=normalizar_delimitador,
        default=None,
        metavar="CARACTER",
        help=(
            "Delimitador del CSV: ',', ';', 'tab' (o '\\t') o '|'. Por defecto "
            "se detecta automáticamente a partir de la cabecera."
        ),
    )
    parser.add_argument(
        "--out-clean",
        default=None,
        metavar="RUTA",
        help="Escribe en RUTA un archivo con las filas que pasaron todas las reglas.",
    )
    parser.add_argument(
        "--report-json",
        default=None,
        metavar="RUTA",
        help="Escribe el reporte de validación en formato JSON en RUTA.",
    )
    parser.add_argument(
        "--report-md",
        default=None,
        metavar="RUTA",
        help="Escribe el reporte de validación en formato Markdown en RUTA.",
    )
    parser.add_argument(
        "--format",
        choices=("auto", "csv", "json"),
        default="auto",
        help="Formato del archivo de entrada. Por defecto se infiere de la extensión.",
    )
    return parser


def normalizar_delimitador(valor: str) -> Optional[str]:
    """Convierte el valor de ``--delimiter`` en un carácter real o ``None``."""
    if valor.lower() == "auto":
        return None
    if valor in ("\\t", "tab"):
        return "\t"
    if len(valor) != 1:
        raise argparse.ArgumentTypeError(
            "el delimitador debe ser un único carácter (, ; \\t |) o 'auto'"
        )
    if valor in ('"', "\n", "\r"):
        raise argparse.ArgumentTypeError(
            "el delimitador no puede ser una comilla ni un salto de línea"
        )
    return valor


def dividir_lista(valores: Optional[Sequence[str]]) -> List[str]:
    """Divide y depura listas de columnas separadas por comas."""
    if not valores:
        return []
    resultado: List[str] = []
    vistos = set()
    for valor in valores:
        for parte in valor.split(","):
            columna = parte.strip()
            if columna and columna not in vistos:
                vistos.add(columna)
                resultado.append(columna)
    return resultado


def elegir_formato(ruta: Path, solicitado: str, texto: Optional[str] = None) -> str:
    """Determina si el archivo de entrada es CSV o JSON."""
    if solicitado != "auto":
        return solicitado
    sufijo = ruta.suffix.lower()
    if sufijo == ".json":
        return "json"
    if sufijo in (".csv", ".tsv", ".txt"):
        return "csv"
    if texto is not None and texto.lstrip().startswith(("[", "{")):
        return "json"
    return "csv"


def contar_fuera_comillas(texto: str, buscado: str) -> int:
    """Cuenta apariciones de un carácter que no están dentro de comillas."""
    cantidad = 0
    entre_comillas = False
    for caracter in texto:
        if caracter == '"':
            entre_comillas = not entre_comillas
        elif caracter == buscado and not entre_comillas:
            cantidad += 1
    return cantidad


def detectar_delimitador(cabecera: str) -> str:
    """Detecta el delimitador más probable a partir de la cabecera."""
    mejor = ","
    mayor = 0
    for candidato in DELIMITADORES_AUTODETECTABLES:
        cantidad = contar_fuera_comillas(cabecera, candidato)
        if cantidad > mayor:
            mayor = cantidad
            mejor = candidato
    return mejor


def leer_csv(
    texto: str,
    delimitador_solicitado: Optional[str],
) -> Tuple[List[str], List[Dict[str, Any]], str]:
    """Lee un CSV y devuelve cabecera, registros y delimitador utilizado."""
    if delimitador_solicitado is None:
        primera_linea = next(
            (linea for linea in texto.splitlines() if linea.strip()),
            "",
        )
        delimitador = detectar_delimitador(primera_linea)
    else:
        delimitador = delimitador_solicitado

    lector = csv.reader(
        io.StringIO(texto, newline=""),
        delimiter=delimitador,
        strict=True,
    )

    cabecera: Optional[List[str]] = None
    try:
        while cabecera is None:
            fila = next(lector, None)
            if fila is None:
                raise ErrorPipeline("El archivo CSV está vacío o no tiene cabecera.")
            if fila:
                cabecera = fila
    except csv.Error as error:
        raise ErrorPipeline(
            f"CSV mal formado cerca de la línea {lector.line_num}: {error}"
        ) from error

    if not any(celda.strip() for celda in cabecera):
        raise ErrorPipeline("La cabecera del CSV está vacía.")

    registros: List[Dict[str, Any]] = []
    numero = 0
    while True:
        try:
            fila = next(lector, None)
        except csv.Error as error:
            raise ErrorPipeline(
                f"CSV mal formado cerca de la línea {lector.line_num}: {error}"
            ) from error
        if fila is None:
            break
        if not fila:
            continue
        numero += 1
        registros.append(
            {
                "numero": numero,
                "linea": lector.line_num,
                "valores": fila,
                "problemas": [],
            }
        )

    return cabecera, registros, delimitador


def leer_json(texto: str) -> Tuple[List[str], List[Dict[str, Any]]]:
    """Lee un JSON con estructura de array de objetos."""
    try:
        datos = json.loads(texto)
    except json.JSONDecodeError as error:
        raise ErrorPipeline(
            "JSON mal formado en línea "
            f"{error.lineno}, columna {error.colno}: {error.msg}"
        ) from error

    if not isinstance(datos, list):
        raise ErrorPipeline(
            "La raíz del JSON debe ser un array de objetos, pero se encontró "
            f"{describir_tipo(datos)}."
        )
    if not datos:
        return [], []
    if not isinstance(datos[0], dict):
        raise ErrorPipeline(
            "La fila 1 del JSON debe ser un objeto, pero se encontró "
            f"{describir_tipo(datos[0])}."
        )

    cabecera = list(datos[0].keys())
    if not cabecera:
        raise ErrorPipeline("El primer objeto del JSON no tiene columnas.")

    registros: List[Dict[str, Any]] = []
    for numero, objeto in enumerate(datos, start=1):
        registros.append(
            {
                "numero": numero,
                "linea": numero,
                "objeto": objeto,
                "problemas": [],
            }
        )

    return cabecera, registros


def describir_tipo(valor: Any) -> str:
    """Describe en español el tipo de un valor de JSON."""
    if isinstance(valor, dict):
        return "un objeto"
    if isinstance(valor, list):
        return "un array"
    if isinstance(valor, str):
        return "una cadena de texto"
    if isinstance(valor, bool):
        return "un valor booleano"
    if isinstance(valor, (int, float)):
        return "un número"
    if valor is None:
        return "null"
    return "un valor de tipo desconocido"


def es_nulo(valor: Any) -> bool:
    """Indica si un valor equivale a nulo para las reglas de calidad."""
    if valor is None:
        return True
    if isinstance(valor, str):
        return valor.strip() == ""
    return False


def clave_json(valor: Any) -> str:
    """Normaliza un valor JSON para comparar duplicados sin ambigüedad de tipos."""
    return json.dumps(valor, ensure_ascii=False, sort_keys=True, separators=(",", ":"))


def validar_columnas_configuradas(
    cabecera: List[str],
    pk: List[str],
    requeridas: List[str],
) -> List[str]:
    """Comprueba que las columnas solicitadas existan y completa las requeridas."""
    if pk:
        faltantes = [columna for columna in pk if columna not in cabecera]
        if faltantes:
            raise ErrorPipeline(
                "La(s) columna(s) clave no existe(n) en el archivo: "
                + ", ".join(faltantes)
            )

    if requeridas:
        faltantes = [columna for columna in requeridas if columna not in cabecera]
        if faltantes:
            raise ErrorPipeline(
                "La(s) columna(s) requerida(s) no existe(n) en el archivo: "
                + ", ".join(faltantes)
            )

    resultado = list(requeridas) if requeridas else list(cabecera)
    for columna in pk:
        if columna not in resultado:
            resultado.append(columna)
    return resultado


def validar_registros(
    registros: List[Dict[str, Any]],
    cabecera: List[str],
    pk: List[str],
    requeridas: List[str],
    formato: str,
) -> None:
    """Aplica las reglas de calidad y agrega los problemas a cada registro."""
    if formato == "csv":
        _validar_registros_csv(registros, cabecera, pk, requeridas)
    else:
        _validar_registros_json(registros, cabecera, pk, requeridas)


def _validar_registros_csv(
    registros: List[Dict[str, Any]],
    cabecera: List[str],
    pk: List[str],
    requeridas: List[str],
) -> None:
    """Valida filas de un CSV."""
    indices_requeridos = [(columna, cabecera.index(columna)) for columna in requeridas]
    indices_pk = [(columna, cabecera.index(columna)) for columna in pk]
    vistos: Dict[Tuple[str, ...], int] = {}

    for registro in registros:
        valores: List[str] = registro["valores"]

        if len(valores) != len(cabecera):
            registro["problemas"].append(
                (
                    "desalineada",
                    "se esperaban "
                    f"{len(cabecera)} columnas y se encontraron {len(valores)}",
                )
            )

        for columna, indice in indices_requeridos:
            if indice < len(valores) and es_nulo(valores[indice]):
                registro["problemas"].append(
                    ("nulo_requerido", f"la columna obligatoria '{columna}' está vacía")
                )

        if not indices_pk:
            continue

        partes: List[str] = []
        clave_completa = True
        for _columna, indice in indices_pk:
            if indice >= len(valores) or es_nulo(valores[indice]):
                clave_completa = False
                break
            partes.append(valores[indice].strip())

        if not clave_completa:
            continue

        clave = tuple(partes)
        if clave in vistos:
            registro["problemas"].append(
                (
                    "duplicado_pk",
                    f"valor(es) {', '.join(partes)} repetido(s); "
                    f"primera aparición en la fila {vistos[clave]}",
                )
            )
        else:
            vistos[clave] = registro["numero"]


def _validar_registros_json(
    registros: List[Dict[str, Any]],
    cabecera: List[str],
    pk: List[str],
    requeridas: List[str],
) -> None:
    """Valida filas de un JSON."""
    conjunto_cabecera = set(cabecera)
    vistos: Dict[Tuple[str, ...], int] = {}

    for registro in registros:
        objeto = registro["objeto"]
        if not isinstance(objeto, dict):
            registro["problemas"].append(
                ("desalineada", "se esperaba un objeto JSON")
            )
            continue

        faltantes = [columna for columna in cabecera if columna not in objeto]
        sobrantes = [columna for columna in objeto if columna not in conjunto_cabecera]
        if faltantes or sobrantes:
            detalles = []
            if faltantes:
                detalles.append("faltan: " + ", ".join(faltantes))
            if sobrantes:
                detalles.append("sobran: " + ", ".join(sobrantes))
            registro["problemas"].append(("desalineada", "; ".join(detalles)))

        for columna in requeridas:
            if columna in objeto and es_nulo(objeto[columna]):
                registro["problemas"].append(
                    (
                        "nulo_requerido",
                        f"la columna obligatoria '{columna}' es nula o está vacía",
                    )
                )

        if not pk:
            continue

        partes: List[str] = []
        clave_completa = True
        for columna in pk:
            if columna not in objeto or es_nulo(objeto[columna]):
                clave_completa = False
                break
            partes.append(clave_json(objeto[columna]))

        if not clave_completa:
            continue

        clave = tuple(partes)
        if clave in vistos:
            registro["problemas"].append(
                (
                    "duplicado_pk",
                    f"valor(es) {', '.join(partes)} repetido(s); "
                    f"primera aparición en la fila {vistos[clave]}",
                )
            )
        else:
            vistos[clave] = registro["numero"]


def calcular_reglas(
    problemas: List[Dict[str, Any]],
    codificacion_ok: bool,
) -> Dict[str, int]:
    """Cuenta cuántas filas están afectadas por cada regla."""
    reglas = {nombre: 0 for nombre in REGLAS}
    reglas["codificacion_utf8"] = 0 if codificacion_ok else 1

    filas_por_regla: Dict[str, set] = {
        nombre: set() for nombre in MAPEO_TIPOS.values()
    }
    for problema in problemas:
        regla = MAPEO_TIPOS.get(problema["tipo"])
        if regla is not None and problema["fila"] is not None:
            filas_por_regla[regla].add(problema["fila"])

    for regla, filas in filas_por_regla.items():
        reglas[regla] = len(filas)
    return reglas


def asegurar_directorio(ruta: Path) -> None:
    """Crea el directorio padre de una ruta de salida si no existe."""
    ruta.parent.mkdir(parents=True, exist_ok=True)


def escribir_limpio(
    ruta_salida: str,
    formato: str,
    cabecera: List[str],
    limpias: List[Dict[str, Any]],
    delimitador: Optional[str],
) -> None:
    """Escribe el archivo limpio con las filas que pasaron todas las reglas."""
    destino = Path(ruta_salida)
    asegurar_directorio(destino)

    if formato == "csv":
        with destino.open("w", encoding="utf-8", newline="") as archivo:
            escritor = csv.writer(
                archivo,
                delimiter=delimitador or ",",
                lineterminator="\n",
            )
            escritor.writerow(cabecera)
            for registro in limpias:
                escritor.writerow(registro["valores"])
        return

    objetos = []
    for registro in limpias:
        objeto = registro["objeto"]
        objetos.append(
            {columna: objeto[columna] for columna in cabecera if columna in objeto}
        )
    with destino.open("w", encoding="utf-8", newline="\n") as archivo:
        json.dump(objetos, archivo, ensure_ascii=False, indent=2)
        archivo.write("\n")


def escribir_reportes(reporte: Dict[str, Any], args: argparse.Namespace) -> None:
    """Escribe los reportes JSON y/o Markdown solicitados."""
    if args.report_json:
        reporte["reporte_json"] = str(Path(args.report_json))
    if args.report_md:
        reporte["reporte_md"] = str(Path(args.report_md))

    if args.report_json:
        destino = Path(args.report_json)
        asegurar_directorio(destino)
        destino.write_text(
            json.dumps(reporte, ensure_ascii=False, indent=2) + "\n",
            encoding="utf-8",
        )

    if args.report_md:
        destino = Path(args.report_md)
        asegurar_directorio(destino)
        destino.write_text(construir_markdown(reporte), encoding="utf-8")


def construir_markdown(reporte: Dict[str, Any]) -> str:
    """Construye el reporte Markdown de la validación."""
    codificacion_ok = reporte["codificacion"]["utf8"] is True
    lineas = [
        "# Reporte de validación ETL",
        "",
        f"- **Archivo:** `{reporte['archivo']}`",
        f"- **Formato:** {reporte['formato'].upper()}",
        f"- **Resultado:** {reporte['resultado']}",
        f"- **Codificación UTF-8:** {'OK' if codificacion_ok else 'ERROR'}",
        f"- **Columnas:** {len(reporte['columnas'])}",
        f"- **Columna(s) clave:** {', '.join(reporte['pk']) or '(ninguna)'}",
        f"- **Columnas requeridas:** {', '.join(reporte['requeridas']) or '(ninguna)'}",
        f"- **Filas totales:** {reporte['filas_totales']}",
        f"- **Filas limpias:** {reporte['filas_limpias']}",
        f"- **Filas defectuosas:** {reporte['filas_defectuosas']}",
    ]

    if reporte["errores_fatales"]:
        lineas.extend(["", "## Errores fatales", ""])
        for error in reporte["errores_fatales"]:
            lineas.append(f"- {escapar_celda(error)}")

    lineas.extend(
        [
            "",
            "## Resumen por regla",
            "",
            "| Regla | Filas afectadas |",
            "| --- | ---: |",
        ]
    )
    for nombre, descripcion in REGLAS.items():
        lineas.append(f"| {descripcion} | {reporte['reglas'][nombre]} |")

    lineas.extend(["", "## Filas defectuosas", ""])
    if reporte["problemas"]:
        lineas.extend(
            [
                "| Fila | Línea | Tipo | Detalle |",
                "| ---: | ---: | --- | --- |",
            ]
        )
        for problema in reporte["problemas"]:
            fila = problema["fila"] if problema["fila"] is not None else "-"
            lineas.append(
                f"| {fila} | {problema['linea']} | {problema['tipo']} | "
                f"{escapar_celda(problema['detalle'])} |"
            )
    else:
        lineas.append("Sin hallazgos.")

    if reporte["salida_limpia"]:
        lineas.extend(["", f"Archivo limpio: `{reporte['salida_limpia']}`"])

    lineas.append("")
    return "\n".join(lineas)


def escapar_celda(valor: Any) -> str:
    """Escapa un valor para usarlo dentro de una tabla Markdown."""
    return str(valor).replace("|", "\\|").replace("\n", " ")


def reporte_base(
    ruta: Path,
    formato: str,
    pk: List[str],
    requeridas: List[str],
) -> Dict[str, Any]:
    """Crea la estructura inicial del reporte de validación."""
    return {
        "archivo": str(ruta),
        "formato": formato,
        "codificacion": {"utf8": None, "bom": False, "error": None},
        "columnas": [],
        "pk": list(pk),
        "requeridas": list(requeridas),
        "filas_totales": 0,
        "filas_limpias": 0,
        "filas_defectuosas": 0,
        "reglas": {nombre: 0 for nombre in REGLAS},
        "problemas": [],
        "errores_fatales": [],
        "resultado": "pendiente",
        "salida_limpia": None,
        "reporte_json": None,
        "reporte_md": None,
    }


def imprimir_resumen(reporte: Dict[str, Any]) -> None:
    """Imprime en consola el resumen y las filas defectuosas."""
    print(f"Archivo: {reporte['archivo']}")
    print(
        f"Formato: {reporte['formato']} | "
        f"Filas: {reporte['filas_totales']} | "
        f"Limpias: {reporte['filas_limpias']} | "
        f"Defectuosas: {reporte['filas_defectuosas']}"
    )

    if reporte["problemas"]:
        print("Filas defectuosas:")
        for problema in reporte["problemas"]:
            fila = problema["fila"] if problema["fila"] is not None else "-"
            print(
                f"  - fila {fila} (línea {problema['linea']}): "
                f"{problema['tipo']} - {problema['detalle']}"
            )
    elif not reporte["errores_fatales"]:
        print("Sin hallazgos: todas las filas cumplen las reglas.")

    if reporte["salida_limpia"]:
        print(f"Archivo limpio: {reporte['salida_limpia']}")
    if reporte["reporte_json"]:
        print(f"Reporte JSON: {reporte['reporte_json']}")
    if reporte["reporte_md"]:
        print(f"Reporte Markdown: {reporte['reporte_md']}")


def finalizar(reporte: Dict[str, Any], args: argparse.Namespace) -> int:
    """Escribe los reportes, imprime el resumen y devuelve el código de salida."""
    if reporte["errores_fatales"]:
        reporte["resultado"] = "error_fatal"
    elif reporte["problemas"]:
        reporte["resultado"] = "con_defectos"
    else:
        reporte["resultado"] = "ok"

    try:
        escribir_reportes(reporte, args)
    except OSError as error:
        mensaje = f"No se pudo escribir el reporte: {error}"
        reporte["errores_fatales"].append(mensaje)
        reporte["resultado"] = "error_fatal"
        print(f"ERROR: {mensaje}", file=sys.stderr)

    imprimir_resumen(reporte)
    return 0 if reporte["resultado"] == "ok" else 1


def abortar(
    reporte: Dict[str, Any],
    args: argparse.Namespace,
    mensaje: str,
) -> int:
    """Registra un error fatal, lo muestra y finaliza la ejecución."""
    reporte["errores_fatales"].append(mensaje)
    print(f"ERROR: {mensaje}", file=sys.stderr)
    return finalizar(reporte, args)


def validar_salidas(
    parser: argparse.ArgumentParser,
    ruta_entrada: Path,
    args: argparse.Namespace,
) -> None:
    """Evita que una salida sobrescriba la entrada o a otra salida."""
    salidas = [
        ("--out-clean", args.out_clean),
        ("--report-json", args.report_json),
        ("--report-md", args.report_md),
    ]
    vistas: Dict[str, str] = {}
    for nombre, valor in salidas:
        if not valor:
            continue
        destino = Path(valor).expanduser()
        if destino.resolve() == ruta_entrada.resolve():
            parser.error(f"{nombre} no puede ser igual al archivo de entrada")
        clave = str(destino.resolve())
        if clave in vistas:
            parser.error(
                f"{nombre} y {vistas[clave]} apuntan al mismo archivo de salida"
            )
        vistas[clave] = nombre


def main(argv: Optional[Sequence[str]] = None) -> int:
    """Punto de entrada del pipeline de validación."""
    parser = crear_parser()
    args = parser.parse_args(argv)

    ruta = Path(args.archivo)
    if not ruta.is_file():
        parser.error(f"no existe el archivo: {ruta}")

    validar_salidas(parser, ruta, args)

    pk = dividir_lista(args.pk)
    requeridas = dividir_lista([args.required]) if args.required is not None else []

    formato = elegir_formato(ruta, args.format)
    reporte = reporte_base(ruta, formato, pk, requeridas)

    try:
        contenido = ruta.read_bytes()
    except OSError as error:
        return abortar(reporte, args, f"No se pudo leer el archivo: {error}")

    reporte["codificacion"]["bom"] = contenido.startswith(b"\xef\xbb\xbf")
    try:
        texto = contenido.decode("utf-8-sig")
    except UnicodeDecodeError as error:
        linea = contenido[: error.start].count(b"\n") + 1
        detalle = (
            f"byte {error.start} (línea aproximada {linea}): {error.reason}"
        )
        reporte["codificacion"]["utf8"] = False
        reporte["codificacion"]["error"] = detalle
        reporte["reglas"]["codificacion_utf8"] = 1
        reporte["problemas"].append(
            {
                "fila": None,
                "linea": linea,
                "tipo": "codificacion",
                "detalle": detalle,
            }
        )
        return abortar(
            reporte,
            args,
            f"El archivo no es UTF-8 válido: {detalle}",
        )

    reporte["codificacion"]["utf8"] = True

    if not texto.strip():
        return abortar(reporte, args, "El archivo está vacío.")

    formato = elegir_formato(ruta, args.format, texto)
    reporte["formato"] = formato

    try:
        if formato == "csv":
            cabecera, registros, delimitador = leer_csv(texto, args.delimiter)
        else:
            cabecera, registros = leer_json(texto)
            delimitador = None
    except ErrorPipeline as error:
        return abortar(reporte, args, str(error))

    reporte["columnas"] = cabecera

    try:
        requeridas = validar_columnas_configuradas(cabecera, pk, requeridas)
    except ErrorPipeline as error:
        return abortar(reporte, args, str(error))

    reporte["requeridas"] = requeridas

    validar_registros(registros, cabecera, pk, requeridas, formato)

    problemas: List[Dict[str, Any]] = []
    for registro in registros:
        for tipo, detalle in registro["problemas"]:
            problemas.append(
                {
                    "fila": registro["numero"],
                    "linea": registro["linea"],
                    "tipo": tipo,
                    "detalle": detalle,
                }
            )

    reporte["problemas"] = problemas
    reporte["filas_totales"] = len(registros)
    reporte["filas_defectuosas"] = len(
        {problema["fila"] for problema in problemas if problema["fila"] is not None}
    )
    reporte["filas_limpias"] = (
        reporte["filas_totales"] - reporte["filas_defectuosas"]
    )
    reporte["reglas"] = calcular_reglas(
        problemas,
        reporte["codificacion"]["utf8"] is True,
    )

    if args.out_clean:
        limpias = [registro for registro in registros if not registro["problemas"]]
        try:
            escribir_limpio(
                args.out_clean,
                formato,
                cabecera,
                limpias,
                delimitador,
            )
            reporte["salida_limpia"] = str(Path(args.out_clean))
        except OSError as error:
            mensaje = f"No se pudo escribir el archivo limpio: {error}"
            reporte["errores_fatales"].append(mensaje)
            print(f"ERROR: {mensaje}", file=sys.stderr)

    return finalizar(reporte, args)


if __name__ == "__main__":
    sys.exit(main())
