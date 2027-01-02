# MC Skin Creator — Registro delle modifiche della mod

## Prossima versione

### Novità
- Aggiunti i quattro stili del sito sopra la libreria e in *Modelli*: *Classico*, *Bare Bones*, *Sfumato* e *Sfumato +*. Elementi, completi, modelli e ricerca seguono quello che scegli.
- Aggiunta l'importazione di una skin da un file PNG: trascinalo sulla finestra del gioco con l'editor aperto, o mettilo nella cartella di importazione. Si apre come nuova skin in *Le mie skin*, oppure va sopra quella attuale come livello.
- Le skin importate possono essere 64 per 64, nel vecchio formato 64 per 32, o una versione ingrandita di uno dei due. L'editor capisce se le braccia sono classiche o sottili, e puoi cambiarlo.
- Aggiunto un pulsante *Casuale* sopra i livelli, che veste un personaggio a caso nello stile scelto. La skin che stavi modificando resta in *Le mie skin*, e una skin casuale che non tocchi viene sostituita dalla successiva.
- Aggiunto *Salva un avatar*: un'immagine del profilo quadrata della tua skin in sedici stili, piatta o in 3D, su sfondo trasparente, a tinta unita o sfumato. Due di essi si possono salvare come GIF animata.
- Aggiunto *Salva un render*: il personaggio intero in un PNG fino a 1536 per 2048 pixel, nella posa e dall'angolazione che scegli.
- Aggiunto *Salva una GIF rotante*: il tuo personaggio che gira su sé stesso, in ciclo continuo.
- Aggiunto *Salva un foglio di rotazione*: tutti i fotogrammi della rotazione in un solo PNG.
- Aggiunta la ricerca della skin di un altro giocatore: scrivi il suo nome, il suo UUID o l'indirizzo di un'immagine di skin nella finestra di importazione. La skin si apre come nuova skin in *Le mie skin*, oppure va sopra quella attuale come livello. Non cambia mai da sola il tuo account Minecraft.
- Aggiunti i pannelli ridimensionabili: trascina il bordo interno della *Libreria* o dei *Livelli* per cambiarne la larghezza, e fai doppio clic per tornare a quella originale. La *Libreria* mostra più o meno elementi per riga, e le larghezze restano dopo un riavvio.
- Aggiunti i nove paesaggi del sito allo *Sfondo* della scena: prato, neve, ciliegi, giungla, canyon, laguna, grotta, palude e inferno.
- Aggiunto un selettore di colore per lo *Sfondo* a tinta unita.
- Aggiunte due pose, *Saluto* e *Posa a T*, nell'editor, nella vista in gioco e nelle immagini esportate.
- Aggiunto un pulsante *.json* in *Le mie skin* che salva la skin in modifica come file di progetto, con livelli, colori e impostazioni. Anche il sito lo apre.
- Aggiunta l'apertura di un progetto `.json` salvato qui o sul sito, trascinandolo sulla finestra del gioco o dalla cartella di importazione. Diventa una nuova skin in *Le mie skin*, e vieni avvisato se uno dei suoi elementi non è più nella libreria.
- Aggiunto il disegno sulla texture della skin: matita, gomma, secchiello, contagocce, linee, rettangoli e uno strumento per le ombre, con varie dimensioni del pennello, uno specchio sinistra/destra e gli ultimi colori usati. Scegli *Texture* o *Entrambe* come vista, e ingrandisci con la rotellina.
- Aggiunta la pittura direttamente sul personaggio in 3D, nella vista *Entrambe*. *Solo esterno* e *Solo interno* limitano il pennello ai vestiti o alla pelle sotto di essi.
- Aggiunto un selettore di colore per gli elementi, il pennello e lo *Sfondo*: un quadrato per scegliere la sfumatura a occhio, una barra per cambiare la tonalità e gli ultimi colori usati. Si apre accanto al personaggio, così vedi il colore cambiare sulla tua skin mentre lo scegli.
- Aggiunto un menù *Dimensione* nella barra in alto, per ingrandire o ridurre l'editor senza toccare la Scala dell'interfaccia del gioco. *Auto* segue la tua finestra.
- Aggiunto un pulsante *Indietro* a sinistra della barra in alto, che esce dall'editor come fa Esc.
- Aggiunto un pannello *Nuova skin*, aperto da *Nuovo*: parti da un corpo vuoto, dalla skin di un giocatore scrivendo il suo nome, il suo UUID o l'indirizzo di un'immagine di skin, o da uno dei *Modelli*. Passando il puntatore su una base la vedi sul personaggio, e i giocatori caricati restano nell'elenco. La skin che stavi modificando resta in *Le mie skin*.

### Miglioramenti
- I livelli possono ora stare in qualsiasi ordine, per esempio un cappello sotto i capelli: non sono più raggruppati per parte del corpo. Le tue skin salvate restano esattamente uguali.
- Un nuovo elemento o completo va ora subito sopra il livello selezionato, invece che sempre in cima. Senza un livello selezionato va ancora in cima.
- Scegliere uno dei *Modelli* crea ora una nuova skin in *Le mie skin*, con il nome del modello. La skin che stavi modificando resta com'era.
- Un pannello chiuso mostra ora il suo nome lungo una barra sottile. Fai clic in un punto qualsiasi della barra per riaprirlo.
- La libreria mostra ogni elemento una volta invece di quattro, e l'editor usa molta meno memoria quando *Modelli* è aperto.
- Passare il puntatore su una skin in *Modelli* o *Le mie skin* la mostra ora sul personaggio, con i suoi livelli accanto. Entrambi si aprono ora a sinistra invece che sopra il personaggio, che puoi ancora girare e ingrandire.
- I campi di testo accettano ora il testo incollato.
- L'editor ricorda ora il tuo *Sfondo*, e ti permette di sceglierlo anche dal menù principale.
- L'editor si legge meglio: nomi, categorie e impostazioni sono ora scritti fino a due volte più grandi, e l'editor cresce con la tua finestra.
- Tutte le categorie della libreria sono ora in un solo elenco accanto agli elementi, a un clic, invece che in due menù.
- Le barre di opacità, tonalità, saturazione e luminosità occupano ora una riga ciascuna, il che lascia più spazio ai livelli. Fai clic destro su una barra per ripristinarla.
- I bordi da trascinare per ridimensionare la *Libreria* e i *Livelli* mostrano ora una piccola maniglia. Si ingrandisce sotto il puntatore, e il cursore diventa una doppia freccia.

### Correzioni
- Corretti i campi di testo dell'editor che ignoravano tutto ciò che scrivevi: la ricerca della libreria, il nome di una skin o di un'esportazione e il codice colore. (Minecraft 26.3 e successive.)
- Corretta la ricerca della libreria che non trovava i nomi accentati finché il server non rispondeva: scrivere `chatains` trova subito "Châtains".
- Corretti *Annulla* e *Ripeti* che lasciavano il pannello *Livelli* com'era: le impostazioni o i colori cambiati subito dopo potevano andare persi.
- Corretto *Annulla* che restava grigio dopo aver nascosto un livello o spostato un cursore.
- Corretti nove colori che mostravano un nome interno, come `icing` o `web`, invece di un'etichetta nelle impostazioni dei colori, sugli elementi delle collezioni Halloween, Natale e Deep freeze.
- Corretti i crediti delle skin predefinite di Minecraft, come Steve e Alex, che dicevano che non sono pubblicate qui.
- Corretta la ricerca della libreria che tralasciava dei risultati quando erano più di 500.
- Corretta l'anteprima di un elemento o di un completo che spariva quando tornavi con il mouse su quello precedente.
- Corrette le tonalità di pelle che nascondevano i vestiti mentre ci passavi sopra il puntatore nella libreria.
- Corretti i comandi che si sovrapponevano o mancavano intorno all'anteprima nelle finestre piccole.
- Corretta la Scala dell'interfaccia che tornava al valore sbagliato dopo aver ridimensionato la finestra con l'editor aperto.
- Corretti i testi dell'editor visibili attraverso le sue finestre, come *Sfondo* sopra *Salva un avatar*. (Minecraft 1.21.5 e precedenti.)
- Corretto il pulsante *+* dei *Livelli* che non faceva nulla quando la *Libreria* era già aperta: ora aggiunge un livello di disegno vuoto sopra quello selezionato, e mostra la texture su cui disegnare.

## 0.6.0 — 2026-12-26

### Novità
- Aggiunto il supporto per Minecraft 26.4 e 26.4.1, su Fabric, Quilt, NeoForge e Forge.

### Correzioni
- Corretti una schermata di avviso prima del menù principale, e i testi e il pulsante del menù della mod mancanti su alcune versioni di Minecraft. (Forge.)
- Corretto l'arresto anomalo del gioco durante il caricamento della mod. (Forge su Minecraft 1.20.6.)
- Corretto Quilt che si rifiutava di caricare la mod. (Minecraft 26.1 e successive.)

## 0.5.0 — 2026-10-01

### Novità
- Aggiunto il supporto per Quilt, su tutte le versioni di Minecraft supportate.
- Aggiunto il supporto per Forge, su tutte le versioni di Minecraft supportate.
- Aggiunto il supporto per tutte le versioni di Minecraft dalla 1.20 alla 26.3.

## 0.4.1 — 2026-09-30

### Novità
- La mod è ora anche su CurseForge: ogni versione stabile viene pubblicata lì oltre che su Modrinth.

## 0.4.0 — 2026-09-30

### Novità
- Aggiunto il supporto per NeoForge, su tutte le versioni di Minecraft supportate.
- Aggiunto il supporto per Minecraft 1.21.10, 26.1 e 26.3.

### Correzioni
- Corretto l'editor che ignorava i clic sinistri. (Minecraft 26.3.)

## 0.3.0 — 2026-09-29

### Miglioramenti
- Le tue skin salvate restano ora sul tuo computer e non sono più condivise tra più macchine.

## 0.2.0 — 2026-09-29

### Novità
- Aggiunto un pulsante *Skin Creator* nel menù principale e nel menù di pausa. Diventa quadrato sugli schermi piccoli.
- Aggiunto il salvataggio automatico: il tuo progetto in corso è ancora lì quando riapri l'editor.
- Aggiunte la ridenominazione e la duplicazione in *Le mie skin*, che ora tiene una sola voce per progetto.
- Aggiunto un pulsante *Copia* ai crediti delle skin, che ora spiegano in parole semplici chi citare.
- Aggiunto il suono di clic del gioco ai pulsanti dell'editor.

### Miglioramenti
- La finestra *Esporta* propone ora per prima cosa di applicare la skin al tuo account, e la invia in background.
- Aprire la finestra *Modelli di partenza* non fa più andare a scatti il gioco.
- Il catalogo si carica più in fretta, usa meno dati e viene ricordato da un avvio all'altro.
- La vista si sceglie ora accanto alla fotocamera e alla posa, e il pulsante che faceva oscillare il braccio nella vista in gioco non c'è più.

### Correzioni
- Corrette le anteprime dei completi mostrate sulla skin rosa predefinita. Un completo sotto il puntatore appare ora sulla skin che stai modificando.
- Corretti i livelli di cui non si potevano cambiare i colori nel pannello *Livelli*.
- Corretto il pulsante di eliminazione in *Le mie skin* che apriva la skin invece di eliminarla. Ora ti chiede prima conferma.
- Corretto un livello che lampeggiava sul personaggio dopo che il puntatore aveva lasciato la sua riga.
- Corretta l'immagine di una skin in *Le mie skin* che non cambiava dopo aver modificato la skin.
- Corretto il titolo della categoria ripetuto sopra una singola categoria nella libreria.
