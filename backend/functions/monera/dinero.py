"""Importes con Decimal, igual que el MotorFinanciero (BigDecimal) de la app."""
from decimal import Decimal, InvalidOperation, ROUND_HALF_UP


def decimal(valor) -> Decimal | None:
    """Convierte un número o texto ("60000", "0,81", 0.81) en Decimal. Devuelve None si no es válido."""
    if valor is None or isinstance(valor, bool):
        return None
    if isinstance(valor, Decimal):
        return valor
    if isinstance(valor, float):
        valor = repr(valor)
    texto = str(valor).strip().replace(" ", "")
    if "," in texto and "." in texto:
        texto = texto.replace(".", "").replace(",", ".")
    else:
        texto = texto.replace(",", ".")
    try:
        resultado = Decimal(texto)
    except InvalidOperation:
        return None
    return resultado if resultado.is_finite() else None


def euros(valor: Decimal) -> str:
    """Formato español: 60000 -> "60.000 €", 60120.4 -> "60.120,40 €", 0.8123 -> "0,8123 €"."""
    decimales = 2 if abs(valor) >= 1 else (4 if abs(valor) >= Decimal("0.01") else 6)
    redondeado = valor.quantize(Decimal(1).scaleb(-decimales), rounding=ROUND_HALF_UP)
    if redondeado == redondeado.to_integral_value():
        redondeado = redondeado.quantize(Decimal(1))  # Importes redondos sin decimales: "60.000 €"
    entero, _, fraccion = f"{abs(redondeado):f}".partition(".")
    grupos = []
    while len(entero) > 3:
        grupos.insert(0, entero[-3:])
        entero = entero[:-3]
    grupos.insert(0, entero)
    texto = ".".join(grupos)
    if fraccion:
        fraccion = fraccion.rstrip("0")
        if len(fraccion) == 1:
            fraccion += "0"
        if fraccion:
            texto += "," + fraccion
    signo = "-" if redondeado < 0 else ""
    return f"{signo}{texto} €"
