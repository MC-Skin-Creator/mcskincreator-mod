# MC Skin Creator — Registro de cambios del mod

## Próxima versión

### Novedades
- Añadidos los sombreros en 3D: un gorro navideño, un sombrero de duende y unos cuernos de reno, puestos encima de la skin. Elige uno y sus colores encima de las capas; cuando aplicas la skin lo ves en ti dentro del juego.
- Añadidos los sombreros 3D de los demás jugadores en multijugador, en un servidor que también tenga el mod instalado. Puedes desactivar *Sombreros 3D de otros* encima de las capas. Los jugadores sin el mod pueden seguir entrando en ese servidor, y en un servidor que no lo tiene solo tú ves tu sombrero.
- Añadidos los cuatro estilos del sitio encima de la biblioteca y en *Modelos*: *Clásico*, *Bare Bones*, *Degradado* y *Degradado +*. Los elementos, los conjuntos, los modelos y la búsqueda siguen el que elijas.
- Añadida la importación de una skin desde un archivo PNG: suéltalo sobre la ventana del juego con el editor abierto, o ponlo en la carpeta de importación. Se abre como una skin nueva en *Mis skins*, o se coloca como capa encima de la actual.
- Las skins importadas pueden medir 64 por 64, el formato antiguo de 64 por 32, o ser una versión ampliada de cualquiera de los dos. El editor deduce si los brazos son clásicos o finos, y puedes cambiarlo.
- Añadido un botón *Aleatorio* encima de las capas, que viste a un personaje al azar en el estilo elegido. La skin que estabas editando se queda en *Mis skins*, y una skin aleatoria que no toques se sustituye por la siguiente.
- Añadido *Guardar un avatar*: una foto de perfil cuadrada de tu skin en dieciséis estilos, planos o en 3D, con fondo transparente, liso o degradado. Dos de ellos se pueden guardar como GIF animado.
- Añadido *Guardar un render*: el personaje entero en un PNG de hasta 1536 por 2048 píxeles, en la pose y desde el ángulo que elijas.
- Añadido *Guardar un GIF giratorio*: tu personaje girando sobre sí mismo, en bucle.
- Añadido *Guardar una hoja de rotación*: todas las imágenes del giro en un solo PNG.
- Añadida la búsqueda de la skin de otro jugador: escribe su nombre, su UUID o la dirección de una imagen de skin en la ventana de importación. La skin se abre como una skin nueva en *Mis skins*, o se coloca como capa encima de la actual. Nunca cambia tu cuenta de Minecraft por sí sola.
- Añadido el cambio de ancho de los paneles: arrastra el borde interior de la *Biblioteca* o de las *Capas* para cambiarlo, y haz doble clic en él para volver al original. La *Biblioteca* muestra más o menos elementos por fila, y los anchos se conservan tras reiniciar.
- Añadidos los nueve paisajes de la web al *Fondo* de la escena: pradera, nieve, cerezos, jungla, cañón, laguna, cueva, pantano e infierno.
- Añadida la elección del color del *Fondo* liso.
- Añadidas dos poses, *Saludando* y *Pose en T*, en el editor, en la vista en el juego y en las imágenes exportadas.
- Añadido un botón *.json* en *Mis skins* que guarda la skin que estás editando en un archivo de proyecto, con sus capas, colores y ajustes. La web también lo abre.
- Añadida la apertura de un proyecto `.json` guardado aquí o en la web, soltándolo sobre la ventana del juego o desde la carpeta de importación. Se convierte en una skin nueva en *Mis skins*, y se te avisa si alguno de sus elementos ya no está en la biblioteca.
- Añadido el dibujo sobre la textura de la skin: lápiz, goma, bote de pintura, cuentagotas, líneas, rectángulos y herramienta de sombreado, con varios tamaños de pincel, un espejo izquierda/derecha y tus últimos colores. Elige la vista *Textura* o *Ambos*, y acerca con la rueda.
- Añadida la pintura directamente sobre el personaje en 3D, en la vista *Ambos*. *Solo externa* y *Solo interna* limitan el pincel a la ropa o a la piel de debajo.
- Añadido un selector de color para los elementos, el pincel y el *Fondo*: un cuadro para elegir el tono a ojo, una barra para cambiar de matiz y tus últimos colores. Se abre junto al personaje: ves cómo cambia el color en tu skin mientras lo eliges.
- Añadido un menú *Tamaño* en la barra superior, para agrandar o reducir el editor sin tocar el Tamaño de interfaz del juego. *Auto* sigue a tu ventana.
- Añadido que los demás jugadores vean tu nueva skin al momento, sin que vuelvas a conectarte, en un servidor que también tenga el mod. Es opcional: los jugadores sin el mod pueden seguir entrando en ese servidor, y también ven las nuevas skins.
- Añadido el comando `/mcskincreator refresh` en esos servidores, para cuando cambias de skin en otro sitio.
- Añadidas las *Skins automáticas* en *Mis skins*: tu skin cambia sola de noche, con armadura, cuando estás herido o hambriento, cuando llueve, bajo el agua, en llamas, en el Nether o en el End. Solo tú ves los cambios, salvo que elijas mostrarlos.
- Añadido *Mostrar mis skins automáticas a los demás* en las *Skins automáticas*: en un servidor que tenga MC Skin Creator, los jugadores que también lo tengan ven cambiar tu skin. *Ver las skins automáticas de los demás* permite ocultar las suyas.
- Añadido un botón *Volver* a la izquierda de la barra superior, que sale del editor igual que Esc.
- Añadido un panel *Skin nueva*, que se abre con *Nuevo*: parte de un cuerpo vacío, de la skin de un jugador escribiendo su nombre, su UUID o la dirección de una imagen de skin, o de uno de los *Modelos*. Apuntar a una opción la muestra en el personaje, y los jugadores cargados se quedan en la lista. La skin que estabas editando se queda en *Mis skins*.

### Mejoras
- Las capas van ahora en el orden que quieras, un sombrero bajo el pelo por ejemplo: ya no se agrupan por parte del cuerpo. Tus skins guardadas siguen exactamente iguales.
- Un elemento o un conjunto nuevo se coloca ahora justo encima de la capa seleccionada, en vez de ir siempre arriba del todo. Sin ninguna capa seleccionada, sigue yendo arriba del todo.
- Elegir uno de los *Modelos* crea ahora una skin nueva en *Mis skins*, con el nombre del modelo. La skin que estabas editando se queda como estaba.
- Un panel plegado muestra ahora su nombre a lo largo de una barra fina. Haz clic en cualquier parte de la barra para volver a abrirlo.
- La biblioteca muestra cada elemento una sola vez en lugar de cuatro, y el editor usa mucha menos memoria una vez abierto *Modelos*.
- Pasar el ratón sobre una skin en *Modelos* o *Mis skins* la muestra ahora en el personaje, con sus capas al lado. Las dos se abren ahora a la izquierda y no delante del personaje, que puedes seguir girando y acercando.
- Los campos de texto aceptan ahora texto pegado.
- El editor recuerda ahora tu *Fondo*, y te deja elegirlo también desde el menú principal.
- El editor se lee mejor: los nombres, las categorías y los ajustes se escriben ahora hasta el doble de grandes, y el editor crece con tu ventana.
- Todas las categorías de la biblioteca están ahora en una sola lista junto a los elementos, a un clic, en lugar de dos menús.
- Las barras de opacidad, tono, saturación y brillo ocupan ahora una línea cada una, lo que deja más sitio a las capas. Haz clic derecho en una barra para restablecerla.
- Los bordes que arrastras para cambiar el ancho de la *Biblioteca* y de las *Capas* muestran ahora un pequeño tirador. Crece bajo el puntero, y el cursor se convierte en una doble flecha.

### Correcciones
- Corregidos los campos de texto del editor, que ignoraban todo lo que escribías: la búsqueda de la biblioteca, el nombre de una skin o de una exportación, y el código de color. (Minecraft 26.3 y posteriores.)
- Corregida la búsqueda de la biblioteca, que no encontraba los nombres con acentos hasta que respondía el servidor: al escribir `chatains` aparece «Châtains» enseguida.
- Corregidos *Deshacer* y *Rehacer*, que dejaban el panel *Capas* como estaba: los ajustes o colores cambiados justo después podían perderse.
- Corregido *Deshacer*, que seguía en gris después de ocultar una capa o mover un deslizador.
- Corregidos nueve colores que mostraban un nombre interno, como `icing` o `web`, en lugar de una etiqueta en los ajustes de color, en los elementos de las colecciones Halloween, Navidad y Gran helada.
- Corregidos los créditos de las skins predeterminadas de Minecraft, como Steve y Alex, que decían que no están publicadas aquí.
- Corregida la búsqueda de la biblioteca, que dejaba resultados fuera cuando había más de 500.
- Corregida la vista previa de un elemento o de un conjunto, que desaparecía al volver con el ratón al anterior.
- Corregidas las pieles, que tapaban la ropa al pasar el ratón sobre ellas en la biblioteca.
- Corregidos los controles que se solapaban o desaparecían alrededor de la vista previa en ventanas pequeñas.
- Corregido el Tamaño de interfaz, que volvía a un valor equivocado tras redimensionar la ventana con el editor abierto.
- Corregidos los textos del editor que se veían a través de sus ventanas, como *Fondo* por encima de *Guardar un avatar*. (Minecraft 1.21.5 y anteriores.)
- Corregido el botón *+* de las *Capas*, que no hacía nada cuando la *Biblioteca* ya estaba abierta: ahora añade una capa de dibujo vacía encima de la seleccionada, y muestra la textura donde dibujar.

## 0.6.0 — 2026-12-26

### Novedades
- Añadida la compatibilidad con Minecraft 26.4 y 26.4.1, en Fabric, Quilt, NeoForge y Forge.

### Correcciones
- Corregida una pantalla de aviso antes del menú principal, y los textos y el botón de menú del mod que faltaban en algunas versiones de Minecraft. (Forge.)
- Corregido el cierre inesperado del juego al cargar el mod. (Forge en Minecraft 1.20.6.)
- Corregido que Quilt se negara a cargar el mod. (Minecraft 26.1 y posteriores.)

## 0.5.0 — 2026-10-01

### Novedades
- Añadida la compatibilidad con Quilt, en todas las versiones de Minecraft compatibles.
- Añadida la compatibilidad con Forge, en todas las versiones de Minecraft compatibles.
- Añadida la compatibilidad con todas las versiones de Minecraft, de la 1.20 a la 26.3.

## 0.4.1 — 2026-09-30

### Novedades
- El mod ya está también en CurseForge: cada versión estable se publica allí, igual que en Modrinth.

## 0.4.0 — 2026-09-30

### Novedades
- Añadida la compatibilidad con NeoForge, en todas las versiones de Minecraft compatibles.
- Añadida la compatibilidad con Minecraft 1.21.10, 26.1 y 26.3.

### Correcciones
- Corregido que el editor ignorara los clics izquierdos. (Minecraft 26.3.)

## 0.3.0 — 2026-09-29

### Mejoras
- Tus skins guardadas se quedan ahora en tu ordenador y ya no se comparten entre equipos.

## 0.2.0 — 2026-09-29

### Novedades
- Añadido un botón *Skin Creator* en el menú principal y en el menú de pausa. Se vuelve cuadrado en pantallas pequeñas.
- Añadido el guardado automático: tu proyecto en curso sigue ahí cuando vuelves a abrir el editor.
- Añadidas las opciones de renombrar y duplicar en *Mis skins*, que ahora guarda una sola entrada por proyecto.
- Añadido un botón *Copiar* en los créditos de la skin, que ahora explican con palabras sencillas a quién dar crédito.
- Añadido el sonido de clic del juego a los botones del editor.

### Mejoras
- La ventana *Exportar* propone ahora primero aplicar la skin en tu cuenta, y la envía en segundo plano.
- Abrir la ventana *Modelos de inicio* ya no da tirones en el juego.
- El catálogo se carga más rápido, usa menos datos y se conserva entre arranques.
- La vista se elige ahora junto a la cámara y la pose, y el botón que balanceaba tu brazo en la vista en juego ha desaparecido.

### Correcciones
- Corregidas las vistas previas de conjuntos que aparecían sobre la skin rosa por defecto. Un conjunto señalado aparece ahora sobre la skin que estás editando.
- Corregido que no se pudieran cambiar los colores de las capas en el panel *Capas*.
- Corregido el botón de eliminar de *Mis skins*, que abría la skin en vez de eliminarla. Ahora pide confirmación antes.
- Corregida una capa que seguía parpadeando en el personaje cuando el puntero salía de su fila.
- Corregida la imagen de una skin en *Mis skins*, que no cambiaba después de editarla.
- Corregido el título de categoría repetido sobre una categoría única en la biblioteca.
