# Acceso y seguridad de la cuenta

Igual en Android, iPhone y web. Las pantallas están en `:ui` (`AccesoScreens.kt`, `CuentaScreens.kt`), las comprobaciones en
`:shared` (`Acceso.kt`) y las llamadas a Firebase en `CuentaRepository.kt` (Android) y `Cuenta.kt` (iPhone y web).

- **Google.** Android: Credential Manager. iPhone: `ASWebAuthenticationSession` con OAuth 2.0 y PKCE (`Google.ios.kt`), sin
  añadir el SDK de Google. Web: ventana del navegador.
- **Registro con correo.** Contraseña de 6 a 24 caracteres. Llega un enlace y no se puede crear el perfil hasta abrirlo.
  Las cuentas anteriores que ya tenían perfil siguen entrando, y ven «Sin confirmar» en Perfil › Correo y contraseña.
- **Contraseña.** Se cambia siempre con un enlace enviado al correo, desde «¿Has olvidado tu contraseña?» o desde el perfil.
- **Cambio de correo.** Pide la contraseña actual (o volver a confirmar con Google) y manda un enlace al correo nuevo. Hasta
  que se abre, sigue valiendo el anterior.

## Lo que hay que tener en la consola de Firebase

- Authentication › Método de acceso: «Correo electrónico/contraseña» y «Google».
- Authentication › Configuración › Política de contraseñas: mínimo 6 y máximo 24, en modo «Notify». Firebase avisa pero no
  obliga, así que en su página, donde se elige la contraseña nueva, el máximo no se aplica. El mínimo de Firebase es siempre 6.
- La huella SHA-1 de cada certificado con el que se firme la app de Android. Está puesta la de depuración del Mac; falta la de
  publicación cuando exista. Después de añadirla hay que volver a descargar `app/google-services.json`.

Si alguien se registró con correo sin confirmarlo y luego entra con Google con ese mismo correo, Firebase conserva la cuenta y
sus datos, pero quita la contraseña antigua. Puede crear otra desde el perfil.
