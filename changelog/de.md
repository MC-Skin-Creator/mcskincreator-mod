# MC Skin Creator — Änderungsprotokoll der Mod

## Nächste Version

### Neu
- Neu: die vier Stile der Website über der Bibliothek und in *Modelle*: *Klassisch*, *Bare Bones*, *Farbverlauf* und *Farbverlauf +*. Elemente, Outfits, Modelle und die Suche richten sich nach dem gewählten Stil.
- Neu: Import eines Skins aus einer PNG-Datei. Zieh sie bei geöffnetem Editor auf das Spielfenster oder leg sie in den Importordner. Sie öffnet sich als neuer Skin in *Meine Skins* oder kommt als Ebene über den aktuellen Skin.
- Importierte Skins dürfen 64 mal 64 groß sein, das alte Format 64 mal 32 haben oder eine vergrößerte Version davon sein. Der Editor erkennt, ob die Arme klassisch oder schmal sind, und du kannst es ändern.
- Neu: eine Schaltfläche *Zufall* über den Ebenen, die eine Figur im gewählten Stil zufällig einkleidet. Der Skin, den du gerade bearbeitet hast, bleibt in *Meine Skins*, und ein zufälliger Skin, den du nicht anrührst, wird durch den nächsten ersetzt.
- Neu: *Avatar speichern*, ein quadratisches Profilbild deines Skins in sechzehn Stilen, flach oder in 3D, auf transparentem, einfarbigem oder verlaufendem Hintergrund. Zwei davon lassen sich als bewegtes GIF speichern.
- Neu: *Rendering speichern*, die ganze Figur als PNG mit bis zu 1536 mal 2048 Pixeln, in der Pose und aus dem Winkel deiner Wahl.
- Neu: *Drehendes GIF speichern*, deine Figur, die sich in einer Endlosschleife auf der Stelle dreht.
- Neu: *Drehbogen speichern*, alle Bilder der Drehung auf einem einzigen PNG.
- Neu: Suche nach dem Skin eines anderen Spielers. Gib im Importfenster seinen Namen, seine UUID oder die Adresse eines Skin-Bildes ein. Der Skin öffnet sich als neuer Skin in *Meine Skins* oder kommt als Ebene über den aktuellen. Dein Minecraft-Konto ändert er nie von selbst.
- Neu: Bedienfelder mit einstellbarer Breite. Zieh am inneren Rand der *Bibliothek* oder der *Ebenen*, um die Breite zu ändern, und doppelklicke ihn für die ursprüngliche. Die *Bibliothek* zeigt mehr oder weniger Elemente pro Zeile, und die Breiten bleiben nach einem Neustart erhalten.
- Neu: die neun Landschaften der Website als *Hintergrund* der Szene: Wiese, Schnee, Kirschbäume, Dschungel, Canyon, Lagune, Höhle, Sumpf und Inferno.
- Neu: eine Farbauswahl für den einfarbigen *Hintergrund*.
- Neu: zwei Posen, *Winken* und *T-Pose*, im Editor, in der Ansicht im Spiel und in den exportierten Bildern.
- Neu: eine Schaltfläche *.json* in *Meine Skins*, die den bearbeiteten Skin als Projektdatei speichert, mit Ebenen, Farben und Einstellungen. Die Website öffnet sie ebenfalls.
- Neu: Öffnen eines hier oder auf der Website gespeicherten `.json`-Projekts, indem du es auf das Spielfenster ziehst oder aus dem Importordner. Es wird ein neuer Skin in *Meine Skins*, und du erfährst, wenn eines seiner Elemente nicht mehr in der Bibliothek ist.
- Neu: Zeichnen auf der Textur des Skins mit Stift, Radierer, Farbeimer, Pipette, Linien, Rechtecken und einem Schattierungswerkzeug, mit Pinselgrößen, einer Links-rechts-Spiegelung und den zuletzt benutzten Farben. Wähle *Textur* oder *Beide* als Ansicht und zoome mit dem Mausrad.
- Neu: Malen direkt auf der Figur in 3D, in der Ansicht *Beide*. *Nur außen* und *Nur innen* beschränken den Pinsel auf die Kleidung oder auf die Haut darunter.
- Neu: eine Farbauswahl für die Elemente, den Pinsel und den *Hintergrund*, mit einem Quadrat, um den Ton nach Augenmaß zu wählen, einem Balken für den Farbton und den zuletzt benutzten Farben. Sie öffnet sich neben der Figur, sodass du die Farbe beim Auswählen auf deinem Skin siehst.
- Neu: ein Menü *Größe* in der oberen Leiste, das den Editor größer oder kleiner macht, ohne die GUI-Größe des Spiels zu ändern. *Auto* richtet sich nach deinem Fenster.
- Neu: eine Schaltfläche *Zurück* links in der oberen Leiste, die den Editor verlässt wie Esc.
- Neu: ein Bereich *Neuer Skin*, den *Neu* öffnet. Beginne mit einem leeren Körper, mit dem Skin eines Spielers über Name, UUID oder die Adresse eines Skin-Bildes oder mit einem der *Modelle*. Zeigst du auf einen Ausgangspunkt, erscheint er auf der Figur, und geladene Spieler bleiben in der Liste. Der Skin, den du gerade bearbeitet hast, bleibt in *Meine Skins*.

### Verbessert
- Ebenen lassen sich jetzt beliebig anordnen, zum Beispiel ein Hut unter den Haaren: Sie sind nicht mehr nach Körperteil gruppiert. Deine gespeicherten Skins sehen genauso aus wie zuvor.
- Ein neues Element oder Outfit kommt jetzt direkt über die ausgewählte Ebene statt immer ganz nach oben. Ohne ausgewählte Ebene kommt es weiterhin nach oben.
- Die Wahl eines der *Modelle* legt jetzt einen neuen Skin mit dem Namen des Modells in *Meine Skins* an. Der Skin, den du gerade bearbeitet hast, bleibt unverändert.
- Ein eingeklapptes Bedienfeld zeigt jetzt seinen Namen entlang einer schmalen Leiste. Klicke irgendwo auf die Leiste, um es wieder zu öffnen.
- Die Bibliothek zeigt jedes Element einmal statt viermal, und der Editor braucht viel weniger Speicher, sobald *Modelle* geöffnet ist.
- Zeigst du in *Modelle* oder *Meine Skins* auf einen Skin, erscheint er jetzt auf der Figur, mit seinen Ebenen daneben. Beide öffnen sich nun links statt über der Figur, die du weiterhin drehen und zoomen kannst.
- Textfelder nehmen jetzt eingefügten Text an.
- Der Editor merkt sich jetzt deinen *Hintergrund* und lässt ihn dich auch vom Hauptmenü aus wählen.
- Der Editor ist leichter zu lesen: Namen, Kategorien und Einstellungen sind jetzt bis zu doppelt so groß, und der Editor wächst mit deinem Fenster.
- Alle Kategorien der Bibliothek stehen jetzt in einer einzigen Liste neben den Elementen, einen Klick entfernt, statt in zwei Menüs.
- Die Balken für Deckkraft, Farbton, Sättigung und Helligkeit brauchen jetzt nur noch je eine Zeile, was mehr Platz für die Ebenen lässt. Ein Rechtsklick auf einen Balken setzt ihn zurück.
- Die Ränder, an denen du die *Bibliothek* und die *Ebenen* in der Breite ziehst, zeigen jetzt einen kleinen Griff. Er wächst unter dem Mauszeiger, und der Zeiger wird zu einem Doppelpfeil.

### Behoben
- Textfelder des Editors, die alles Getippte ignorierten, behoben: die Suche der Bibliothek, der Name eines Skins oder Exports und der Farbcode. (Minecraft 26.3 und neuer.)
- Suche der Bibliothek, die Namen mit Akzenten bis zur Antwort des Servers übersah, behoben: `chatains` findet „Châtains“ sofort.
- *Rückgängig* und *Wiederholen*, die die *Ebenen* nicht aktualisierten, behoben: Direkt danach geänderte Einstellungen oder Farben konnten verloren gehen.
- *Rückgängig*, das nach dem Ausblenden einer Ebene oder dem Bewegen eines Reglers ausgegraut blieb, behoben.
- Neun Farben, die in den Farbeinstellungen einen internen Namen wie `icing` oder `web` statt einer Bezeichnung zeigten, behoben. Betroffen waren Teile der Kollektionen Halloween, Weihnachten und Deep freeze.
- Angaben zu den Standardskins von Minecraft wie Steve und Alex, laut denen sie hier nicht veröffentlicht sind, behoben.
- Suche der Bibliothek, die bei mehr als 500 Treffern welche ausließ, behoben.
- Vorschau eines Elements oder Outfits, die verschwand, wenn du mit der Maus zum vorherigen zurückgingst, behoben.
- Hauttöne, die die Kleidung verdeckten, während du in der Bibliothek auf sie zeigtest, behoben.
- Überlappende oder fehlende Bedienelemente rund um die Vorschau in kleinen Fenstern behoben.
- Falsche GUI-Größe nach einer Größenänderung des Fensters bei geöffnetem Editor behoben.
- Texte des Editors, die durch seine Fenster hindurch zu sehen waren, etwa *Hintergrund* über *Avatar speichern*, behoben. (Minecraft 1.21.5 und älter.)
- Schaltfläche *+* der *Ebenen*, die bei bereits geöffneter *Bibliothek* nichts tat, behoben: Sie fügt jetzt eine leere Zeichenebene über der ausgewählten hinzu und zeigt die Textur zum Bemalen.

## 0.6.0 — 2026-12-26

### Neu
- Neu: Unterstützung für Minecraft 26.4 und 26.4.1, auf Fabric, Quilt, NeoForge und Forge.

### Behoben
- Warnbildschirm vor dem Hauptmenü sowie fehlende Texte und fehlende Menüschaltfläche der Mod in manchen Minecraft-Versionen behoben. (Forge.)
- Absturz des Spiels beim Laden der Mod behoben. (Forge mit Minecraft 1.20.6.)
- Quilt, das sich weigerte, die Mod zu laden, behoben. (Minecraft 26.1 und neuer.)

## 0.5.0 — 2026-10-01

### Neu
- Neu: Unterstützung für Quilt, in jeder unterstützten Minecraft-Version.
- Neu: Unterstützung für Forge, in jeder unterstützten Minecraft-Version.
- Neu: Unterstützung für jede Minecraft-Version von 1.20 bis 26.3.

## 0.4.1 — 2026-09-30

### Neu
- Die Mod gibt es jetzt auch auf CurseForge: Jede stabile Version erscheint dort ebenso wie auf Modrinth.

## 0.4.0 — 2026-09-30

### Neu
- Neu: Unterstützung für NeoForge, in jeder unterstützten Minecraft-Version.
- Neu: Unterstützung für Minecraft 1.21.10, 26.1 und 26.3.

### Behoben
- Editor, der Linksklicks ignorierte, behoben. (Minecraft 26.3.)

## 0.3.0 — 2026-09-29

### Verbessert
- Deine gespeicherten Skins bleiben jetzt auf deinem Computer und werden nicht mehr zwischen mehreren Rechnern geteilt.

## 0.2.0 — 2026-09-29

### Neu
- Neu: eine Schaltfläche *Skin Creator* im Hauptmenü und im Pausenmenü. Auf kleinen Bildschirmen wird sie quadratisch.
- Neu: automatisches Speichern. Dein laufendes Projekt ist noch da, wenn du den Editor wieder öffnest.
- Neu: Umbenennen und Duplizieren in *Meine Skins*, das jetzt einen einzigen Eintrag pro Projekt behält.
- Neu: eine Schaltfläche *Kopieren* bei den Skin-Angaben, die jetzt in einfachen Worten erklären, wer zu nennen ist.
- Neu: das Klickgeräusch des Spiels für die Schaltflächen des Editors.

### Verbessert
- Das Fenster *Exportieren* bietet jetzt zuerst an, den Skin auf dein Konto anzuwenden, und sendet ihn im Hintergrund.
- Das Öffnen des Fensters *Startmodelle* lässt das Spiel nicht mehr ruckeln.
- Der Katalog lädt schneller, verbraucht weniger Daten und bleibt zwischen den Starts erhalten.
- Die Ansicht wählst du jetzt neben Kamera und Pose, und die Schaltfläche, die deinen Arm in der Ansicht im Spiel schwang, ist weg.

### Behoben
- Outfit-Vorschauen, die auf dem rosa Standardskin erschienen, behoben. Ein Outfit unter dem Mauszeiger erscheint jetzt auf dem Skin, den du bearbeitest.
- Ebenen, deren Farben sich in den *Ebenen* nicht ändern ließen, behoben.
- Löschen-Schaltfläche in *Meine Skins*, die den Skin öffnete, statt ihn zu löschen, behoben. Sie fragt jetzt zuerst nach einer Bestätigung.
- Ebene, die auf der Figur blinkte, nachdem der Mauszeiger ihre Zeile verlassen hatte, behoben.
- Bild eines Skins in *Meine Skins*, das sich nach dem Bearbeiten nicht änderte, behoben.
- Kategorietitel, der über einer einzelnen Kategorie der Bibliothek doppelt stand, behoben.
