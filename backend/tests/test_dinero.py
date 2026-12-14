from decimal import Decimal

from monera.dinero import decimal, euros


def test_decimal_acepta_formatos_de_la_app():
    assert decimal("60000") == Decimal("60000")
    assert decimal("0,81") == Decimal("0.81")
    assert decimal("1.368,50") == Decimal("1368.50")
    assert decimal(0.1) == Decimal("0.1")
    assert decimal("abc") is None
    assert decimal(None) is None
    assert decimal(True) is None


def test_euros_en_formato_espanol():
    assert euros(Decimal("60000")) == "60.000 €"
    assert euros(Decimal("60120.4")) == "60.120,40 €"
    assert euros(Decimal("1368.5")) == "1.368,50 €"
    assert euros(Decimal("0.81")) == "0,81 €"
    assert euros(Decimal("0.1044")) == "0,1044 €"
    assert euros(Decimal("426")) == "426 €"
