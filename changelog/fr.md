# MC Skin Creator — Journal des modifications du mod

## Prochaine version

### Nouveautés
- Ajout des chapeaux en 3D : un bonnet de Noël, un chapeau de lutin et des bois de renne, posés par-dessus le skin. Choisissez-en un et ses couleurs au-dessus des calques ; une fois le skin appliqué, vous le voyez sur vous en jeu.
- Ajout des chapeaux 3D des autres joueurs en multijoueur, sur un serveur où le mod est installé lui aussi. Vous pouvez désactiver *Chapeaux 3D des autres* au-dessus des calques. Les joueurs sans le mod peuvent toujours rejoindre ce serveur, et sur un serveur qui ne l'a pas, vous seul voyez votre chapeau.
- Ajout des quatre styles du site au-dessus de la bibliothèque et dans *Modèles* : *Classique*, *Bare Bones*, *Dégradé* et *Dégradé +*. Les éléments, les tenues, les modèles et la recherche suivent celui que vous choisissez.
- Ajout de l'import d'un skin depuis un fichier PNG : déposez-le sur la fenêtre du jeu quand l'éditeur est ouvert, ou mettez-le dans le dossier d'import. Il s'ouvre comme un nouveau skin dans *Mes skins*, ou se pose en calque par-dessus le skin en cours.
- Les skins importés peuvent faire 64 sur 64, l'ancien format 64 sur 32, ou être une version agrandie de l'un des deux. L'éditeur devine si les bras sont classiques ou fins, et vous pouvez le changer.
- Ajout d'un bouton *Aléatoire* au-dessus des calques, qui habille un personnage au hasard dans le style choisi. Le skin que vous modifiiez reste dans *Mes skins*, et un skin aléatoire auquel vous ne touchez pas est remplacé par le suivant.
- Ajout de *Enregistrer un avatar* : une photo de profil carrée de votre skin, en seize styles, à plat ou en 3D, sur un fond transparent, uni ou dégradé. Deux d'entre eux peuvent s'enregistrer en GIF animé.
- Ajout de *Enregistrer un rendu* : le personnage entier dans un PNG allant jusqu'à 1536 par 2048 pixels, dans la pose et sous l'angle de votre choix.
- Ajout de *Enregistrer un GIF tournant* : votre personnage qui tourne sur lui-même, en boucle.
- Ajout de *Enregistrer une planche de rotation* : toutes les images de la rotation sur un seul PNG.
- Ajout de la recherche du skin d'un autre joueur : tapez son pseudo, son UUID ou l'adresse d'une image de skin dans la fenêtre d'import. Le skin s'ouvre comme un nouveau skin dans *Mes skins*, ou se pose en calque par-dessus le skin en cours. Il ne change jamais votre compte Minecraft tout seul.
- Ajout du redimensionnement des panneaux : tirez le bord intérieur de la *Bibliothèque* ou des *Calques* pour changer leur largeur, et double-cliquez dessus pour retrouver celle d'origine. La *Bibliothèque* affiche plus ou moins d'éléments par ligne, et les largeurs sont conservées après un redémarrage.
- Ajout des neuf paysages du site dans le *Fond* de la scène : prairie, neige, cerisiers, jungle, canyon, lagon, grotte, marais et enfer.
- Ajout du choix de la couleur du *Fond* uni.
- Ajout de deux poses, *Salut* et *T-pose*, dans l'éditeur, dans la vue en jeu et dans les images exportées.
- Ajout d'un bouton *.json* dans *Mes skins*, qui enregistre le skin en cours dans un fichier de projet, avec ses calques, ses couleurs et ses réglages. Le site l'ouvre aussi.
- Ajout de l'ouverture d'un projet `.json` enregistré ici ou sur le site, en le déposant sur la fenêtre du jeu ou depuis le dossier d'import. Il devient un nouveau skin dans *Mes skins*, et vous êtes prévenu si un de ses éléments n'est plus dans la bibliothèque.
- Ajout du dessin sur la texture du skin : crayon, gomme, pot de peinture, pipette, lignes, rectangles et outil d'ombrage, avec plusieurs tailles de pinceau, un miroir gauche/droite et vos dernières couleurs. Choisissez l'affichage *Texture* ou *Les deux*, et zoomez avec la molette.
- Ajout de la peinture directement sur le personnage en 3D, dans l'affichage *Les deux*. *Externe seul* et *Interne seul* limitent le pinceau aux vêtements ou à la peau dessous.
- Ajout d'un sélecteur de couleur pour les éléments, le pinceau et le *Fond* : un carré pour choisir la nuance à l'œil, une barre pour changer de teinte, et vos dernières couleurs. Il s'ouvre à côté du personnage : vous voyez la couleur changer sur votre skin pendant que vous la choisissez.
- Ajout d'un menu *Taille* dans la barre du haut, pour agrandir ou réduire l'éditeur sans toucher à la Taille de l'interface du jeu. *Auto* suit votre fenêtre.
- Ajout de l'affichage immédiat de votre nouveau skin chez les autres joueurs, sans vous reconnecter, sur un serveur qui a aussi le mod. C'est facultatif : les joueurs sans le mod peuvent toujours rejoindre ce serveur, et ils voient aussi les nouveaux skins.
- Ajout de la commande `/mcskincreator refresh` sur un tel serveur, pour quand vous changez de skin ailleurs.
- Ajout des *Skins automatiques* dans *Mes skins* : votre skin change tout seul la nuit, en armure, quand vous êtes blessé ou affamé, quand il pleut, sous l'eau, en feu, dans le Nether ou dans l'End. Vous seul voyez ces changements, sauf si vous choisissez de les montrer.
- Ajout de *Montrer mes skins automatiques aux autres* dans les *Skins automatiques* : sur un serveur qui a MC Skin Creator, les joueurs qui l'ont aussi voient votre skin changer. *Voir les skins automatiques des autres* permet de couper les leurs.
- Ajout d'un bouton *Retour* à gauche de la barre du haut, qui quitte l'éditeur comme le fait Échap.
- Ajout d'un panneau *Nouveau skin*, ouvert par *Nouveau* : partez d'un corps vierge, du skin d'un joueur en tapant son pseudo, son UUID ou l'adresse d'une image de skin, ou de l'un des *Modèles*. Pointer un départ le montre sur le personnage, et les joueurs chargés restent dans la liste. Le skin que vous modifiiez reste dans *Mes skins*.

### Améliorations
- Les calques se rangent maintenant dans l'ordre que vous voulez, un chapeau sous les cheveux par exemple : ils ne sont plus groupés par partie du corps. Vos skins enregistrés restent exactement les mêmes.
- Un nouvel élément ou une tenue se place maintenant juste au-dessus du calque sélectionné, au lieu d'aller toujours tout en haut. Sans calque sélectionné, il va toujours en haut.
- Choisir un des *Modèles* crée maintenant un nouveau skin dans *Mes skins*, au nom du modèle. Le skin que vous modifiiez reste tel quel.
- Un panneau replié affiche maintenant son nom le long d'une fine barre. Cliquez n'importe où sur la barre pour le rouvrir.
- La bibliothèque montre chaque élément une seule fois au lieu de quatre, et l'éditeur prend beaucoup moins de mémoire une fois *Modèles* ouvert.
- Survoler un skin dans *Modèles* ou *Mes skins* le montre maintenant sur le personnage, avec ses calques à côté. Les deux s'ouvrent désormais à gauche et non plus devant le personnage, que vous pouvez toujours tourner et zoomer.
- Les champs de texte acceptent maintenant le texte collé.
- L'éditeur retient maintenant votre *Fond*, et vous laisse aussi le choisir depuis le menu principal.
- L'éditeur est plus lisible : les noms, les catégories et les réglages sont maintenant écrits jusqu'à deux fois plus gros, et l'éditeur grandit avec votre fenêtre.
- Toutes les catégories de la bibliothèque sont maintenant dans une seule liste à côté des éléments, à un clic, au lieu de deux menus.
- Les barres d'opacité, de teinte, de saturation et de luminosité tiennent maintenant sur une ligne chacune, ce qui laisse plus de place aux calques. Un clic droit sur une barre la réinitialise.
- Les bords à faire glisser pour redimensionner la *Bibliothèque* et les *Calques* montrent maintenant une petite poignée. Elle grossit sous le pointeur, et le curseur devient une double flèche.

### Corrections
- Correction des champs de texte de l'éditeur qui ignoraient tout ce que vous tapiez : la recherche de la bibliothèque, le nom d'un skin ou d'un export, et le code couleur. (Minecraft 26.3 et plus.)
- Correction de la recherche de la bibliothèque qui manquait les noms accentués avant la réponse du serveur : taper `chatains` trouve « Châtains » tout de suite.
- Correction d'*Annuler* et *Rétablir* qui laissaient le panneau *Calques* tel quel : les réglages ou les couleurs changés juste après pouvaient être perdus.
- Correction d'*Annuler* qui restait grisé après avoir masqué un calque ou déplacé un curseur.
- Correction de neuf couleurs qui affichaient un nom interne, comme `icing` ou `web`, au lieu d'un libellé dans les réglages de couleur, sur les éléments des collections Halloween, Noël et Grand gel.
- Correction des crédits des skins par défaut de Minecraft, comme Steve et Alex, qui disaient qu'ils ne sont pas publiés ici.
- Correction de la recherche de la bibliothèque qui laissait des résultats de côté au-delà de 500.
- Correction de l'aperçu d'un élément ou d'une tenue qui disparaissait quand vous reveniez sur le précédent avec la souris.
- Correction des peaux qui cachaient les vêtements quand vous les survoliez dans la bibliothèque.
- Correction des commandes qui se chevauchaient ou disparaissaient autour de l'aperçu dans les petites fenêtres.
- Correction de la Taille de l'interface qui revenait à la mauvaise valeur après un redimensionnement de la fenêtre avec l'éditeur ouvert.
- Correction des textes de l'éditeur qui se voyaient à travers ses fenêtres, comme *Fond* par-dessus *Enregistrer un avatar*. (Minecraft 1.21.5 et moins.)
- Correction du bouton *+* des *Calques* qui ne faisait rien quand la *Bibliothèque* était déjà ouverte : il ajoute maintenant un calque de dessin vide au-dessus du calque sélectionné, et affiche la texture où dessiner.

## 0.6.0 — 2026-12-26

### Nouveautés
- Ajout de la prise en charge de Minecraft 26.4 et 26.4.1, sur Fabric, Quilt, NeoForge et Forge.

### Corrections
- Correction d'un écran d'avertissement avant le menu principal, et des textes et du bouton de menu du mod absents sur certaines versions de Minecraft. (Forge.)
- Correction du plantage du jeu au chargement du mod. (Forge sur Minecraft 1.20.6.)
- Correction de Quilt qui refusait de charger le mod. (Minecraft 26.1 et plus.)

## 0.5.0 — 2026-10-01

### Nouveautés
- Ajout de la prise en charge de Quilt, sur toutes les versions de Minecraft prises en charge.
- Ajout de la prise en charge de Forge, sur toutes les versions de Minecraft prises en charge.
- Ajout de la prise en charge de toutes les versions de Minecraft, de la 1.20 à la 26.3.

## 0.4.1 — 2026-09-30

### Nouveautés
- Le mod est maintenant aussi sur CurseForge : chaque version stable y est publiée, comme sur Modrinth.

## 0.4.0 — 2026-09-30

### Nouveautés
- Ajout de la prise en charge de NeoForge, sur toutes les versions de Minecraft prises en charge.
- Ajout de la prise en charge de Minecraft 1.21.10, 26.1 et 26.3.

### Corrections
- Correction de l'éditeur qui ignorait les clics gauches. (Minecraft 26.3.)

## 0.3.0 — 2026-09-29

### Améliorations
- Vos skins enregistrés restent maintenant sur votre ordinateur et ne sont plus partagés entre vos machines.

## 0.2.0 — 2026-09-29

### Nouveautés
- Ajout d'un bouton *Skin Creator* dans le menu principal et le menu pause. Il devient carré sur les petits écrans.
- Ajout de l'enregistrement automatique : votre projet en cours est toujours là quand vous rouvrez l'éditeur.
- Ajout du renommage et de la duplication dans *Mes skins*, qui garde maintenant une seule entrée par projet.
- Ajout d'un bouton *Copier* aux crédits du skin, qui expliquent maintenant simplement qui créditer.
- Ajout du son de clic du jeu aux boutons de l'éditeur.

### Améliorations
- La fenêtre *Exporter* propose maintenant d'abord d'appliquer le skin sur votre compte, et l'envoie en arrière-plan.
- L'ouverture de la fenêtre *Modèles de départ* ne fait plus saccader le jeu.
- Le catalogue se charge plus vite, consomme moins de données et est gardé d'un lancement à l'autre.
- L'affichage se choisit maintenant à côté de la caméra et de la pose, et le bouton qui balançait votre bras dans la vue en jeu a disparu.

### Corrections
- Correction des aperçus de tenues affichés sur le skin rose par défaut. Une tenue survolée apparaît maintenant sur le skin que vous modifiez.
- Correction des calques dont les couleurs ne pouvaient pas être changées dans le panneau *Calques*.
- Correction du bouton de suppression de *Mes skins* qui ouvrait le skin au lieu de le supprimer. Il demande maintenant d'abord confirmation.
- Correction d'un calque qui continuait de clignoter sur le personnage après que le pointeur avait quitté sa ligne.
- Correction de l'image d'un skin dans *Mes skins* qui ne changeait pas après sa modification.
- Correction du titre de catégorie répété au-dessus d'une catégorie unique dans la bibliothèque.
