# Fase 2 · Precisión y robustez financiera

## Qué cambia en Monera

- **Cartera** muestra el resultado monetario y el porcentaje por activo en el desglose de cada periodo. La ventana se acota si faltan precios. Si no queda un intervalo útil, se explica el motivo.
- **Resumen semanal** usa el mismo motor y exige cobertura para toda la semana o desde la primera operación. Si falta cobertura, la entrada al generador de texto queda sin variación. Los resúmenes guardados anteriormente no se regeneran.
- **Perfil → Estadísticas** muestra capital aportado, ventas netas, inversión neta y comisiones incluidas. El historial aplica las mismas reglas a su selección.
- **Detalle de activo** separa unidades disponibles y en Earn, base de coste y resultados. Una base incompleta se indica expresamente.
- **Earn** muestra el resultado de una retirada en unidades y porcentaje cuando se conocen el principal y lo recibido. La valoración parcial se marca como tal.
- **¿Y si…?** cancela la simulación cuando falta una cotización necesaria. Solo utiliza la base de ejemplo de 1.000 € si no hay posiciones.

## Arquitectura

| Archivo | Responsabilidad |
| --- | --- |
| `data/MotorFinanciero.kt` | Operaciones decimales, unidades, balance, coste medio móvil y variación de un periodo |
| `data/PeriodoFinanciero.kt` | Cobertura, ventana temporal, valoración conjunta y resultados por activo |
| `data/Historico.kt` | Series y saldos en orden cronológico, flujos de compraventa y saldos iniciales |
| `data/earn/CalculoEarn.kt` | Traslados internos, aportaciones externas, valoración de stake y retiradas |
| `ui/screens/EvolucionCartera.kt` | Selección de series y adaptación a los estados de Cartera y Resumen |
| `data/amigos/CalculoEstadisticas.kt` y `Simulacion.kt` | Rendimiento acumulado de las operaciones registradas y escenarios hipotéticos |
| `app/src/test/java/com/josemanuel/monera/MotorFinancieroTest.kt` | Regresiones y conciliación entre pantallas |

## Precisión y compatibilidad

Se conservan los nombres y los tipos numéricos de los documentos de Firestore. No hay migración masiva ni cambios en reglas de acceso. Los documentos antiguos sin comisión siguen teniendo comisión cero. Las lecturas descartan las operaciones con magnitudes no finitas o negativas. Una operación inválida omitida puede dejar un historial incompleto.

La migración decimal es progresiva. Los modelos persistidos, cotizaciones y valores entregados a Compose continúan siendo Double. Los cálculos convierten mediante BigDecimal.valueOf. Esto evita acumular ruido binario al sumar, pero no recupera dígitos que ya se perdieron en Firebase. Tampoco garantiza 18 cifras significativas al persistir. Las divisiones financieras usan DECIMAL128 (34 cifras significativas) y el cálculo de unidades a partir de euros usa hasta 18 decimales con HALF_EVEN. Al introducir unidades se conserva la cantidad indicada sin recalcularla desde el importe. El formato de unidades permite hasta 18 decimales. Los importes se presentan en céntimos con HALF_EVEN. Las cotizaciones pequeñas disponen de más decimales.

## Convenciones

- **Capital aportado** suma las compras con sus comisiones. **Recuperado** suma las ventas menos sus comisiones. **Neto invertido** es la diferencia. Los saldos iniciales se contabilizan aparte. Las comisiones mostradas ya están incorporadas.
- El **coste medio** se recalcula al comprar. Las ventas descargan el coste proporcional y descuentan su comisión de la venta. Al vender todo se descarga la base completa. En empates de fecha las entradas preceden a las ventas y se usa el identificador para desempatar. Si faltan compras se calcula internamente solo la parte conocida y se evita presentar el resultado como completo. Un saldo de coste desconocido no da lugar a una ganancia fiable.
- El **resultado del periodo** es el valor final menos el inicial menos los flujos netos en el intervalo abierto al inicio y cerrado al final. Cada flujo pesa por la fracción del intervalo restante. La rentabilidad queda sin porcentaje si la base ponderada no es positiva. Referencia metodológica en el [manual GIPS sobre flujos ponderados](https://www.gipsstandards.org/wp-content/uploads/2021/03/gips_standards_handbook_for_asset_owners.pdf#page=71).
- **Amigos** mantiene su alcance de operaciones registradas. El porcentaje acumulado compara el valor de esas posiciones más las ventas netas con las compras y saldos iniciales de coste conocido. No es el porcentaje temporal de Cartera con Earn. Los ajustes privados de staking no se publican como operaciones sociales.
- Las transferencias a Earn no son aportaciones. Si parte de la delegación se financia fuera de la cartera, solo esa fracción entra como flujo. Al retirar fuera se usa el importe recibido en la moneda de retorno cuando consta. Para una subnet se comparan TAO recibidos con TAO aportados, no con unidades alpha. Es variación de unidades, no una tasa anual ni una estimación de recompensas futuras.
- Las subnets se agrupan con TAO para atribuir el resultado sin convertir un traspaso en pérdida. Si solo existen siete días de serie, Cartera limita el periodo afectado y Resumen omite las cifras sin cobertura. Los precios horarios de CoinGecko conservan la aproximación temporal de la fase 1.

## Verificación y mantenimiento

Con el entorno Android configurado, ejecutar en PowerShell desde la raíz.

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest
.\gradlew.bat :app:connectedDebugAndroidTest
```

Para contrastar manualmente las cifras, registrar en una cuenta de prueba una compra de una unidad por 100 € con 2 € de comisión y una venta de media unidad por 60 € con 1 € de comisión. El coste medio es 102 €, la base restante 51 €, la ganancia realizada 8 €, las comisiones 3 € y el neto invertido 43 €. A una cotización de 100 €, el valor actual es 50 € y la pérdida latente 1 €. El resultado acumulado es 7 €.

Al añadir métricas, calcularlas en la capa de datos, reutilizar la ventana y los flujos de evaluarPeriodo y contrastar el mismo escenario en ambas pantallas. Antes de migrar la persistencia a decimales exactos, versionar el esquema y probar lectura y escritura con clientes antiguos.
