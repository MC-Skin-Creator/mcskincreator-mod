# MC Skin Creator — Registro de alterações do mod

## Próxima versão

### Novidades
- Adicionados os quatro estilos do site acima da biblioteca e em *Modelos*: *Clássico*, *Bare Bones*, *Degradê* e *Degradê +*. Os elementos, os trajes, os modelos e a busca seguem o que você escolher.
- Adicionada a importação de uma skin de um arquivo PNG: solte-o na janela do jogo com o editor aberto ou coloque-o na pasta de importação. Ele abre como uma nova skin em *Minhas skins* ou entra por cima da atual como uma camada.
- As skins importadas podem ter 64 por 64, o antigo formato 64 por 32 ou ser uma versão ampliada de qualquer um deles. O editor descobre se os braços são clássicos ou finos, e você pode mudar isso.
- Adicionado um botão *Aleatória* acima das camadas, que veste um personagem ao acaso no estilo escolhido. A skin que você estava editando fica em *Minhas skins*, e uma skin aleatória em que você não mexer é substituída pela próxima.
- Adicionado *Salvar um avatar*: uma foto de perfil quadrada da sua skin em dezesseis estilos, plana ou em 3D, com fundo transparente, liso ou em degradê. Dois deles podem ser salvos como GIF animado.
- Adicionado *Salvar uma renderização*: o personagem inteiro em um PNG de até 1536 por 2048 pixels, na pose e no ângulo que você escolher.
- Adicionado *Salvar um GIF giratório*: seu personagem girando no lugar, sem parar.
- Adicionado *Salvar uma folha de rotação*: todos os quadros do giro em um único PNG.
- Adicionada a busca da skin de outro jogador: digite o nome, o UUID ou o endereço de uma imagem de skin na janela de importação. A skin abre como uma nova skin em *Minhas skins* ou entra por cima da atual como uma camada. Ela nunca altera sua conta do Minecraft sozinha.
- Adicionados painéis redimensionáveis: arraste a borda interna da *Biblioteca* ou das *Camadas* para mudar a largura e clique duas vezes nela para voltar à original. A *Biblioteca* mostra mais ou menos elementos por linha, e as larguras são mantidas depois de reiniciar.
- Adicionadas as nove paisagens do site ao *Fundo* da cena: campina, neve, cerejeiras, selva, cânion, lagoa, caverna, pântano e inferno.
- Adicionado um seletor de cor para o *Fundo* liso.
- Adicionadas duas poses, *Acenando* e *Pose em T*, no editor, na visão dentro do jogo e nas imagens exportadas.
- Adicionado um botão *.json* em *Minhas skins* que salva a skin em edição como um arquivo de projeto, com suas camadas, cores e configurações. O site também o abre.
- Adicionada a abertura de um projeto `.json` salvo aqui ou no site, soltando-o na janela do jogo ou pela pasta de importação. Ele vira uma nova skin em *Minhas skins*, e você é avisado quando um dos elementos não está mais na biblioteca.
- Adicionado o desenho na textura da skin: lápis, borracha, balde de tinta, conta-gotas, linhas, retângulos e uma ferramenta de sombreado, com tamanhos de pincel, espelho esquerda/direita e as últimas cores usadas. Escolha *Textura* ou *Ambas* como visualização e dê zoom com a roda do mouse.
- Adicionada a pintura direto no personagem em 3D, na visualização *Ambas*. *Só externa* e *Só interna* limitam o pincel às roupas ou à pele embaixo delas.
- Adicionado um seletor de cor para os elementos, o pincel e o *Fundo*: um quadrado para escolher o tom a olho, uma barra para mudar o matiz e as últimas cores usadas. Ele abre ao lado do personagem, então você vê a cor mudar na sua skin enquanto escolhe.
- Adicionado um menu *Tamanho* na barra superior, para aumentar ou diminuir o editor sem mexer na Escala da interface do jogo. *Auto* acompanha sua janela.
- Adicionado um botão *Voltar* à esquerda da barra superior, que sai do editor como o Esc.
- Adicionado um painel *Nova skin*, aberto por *Novo*: comece com um corpo vazio, com a skin de um jogador digitando o nome, o UUID ou o endereço de uma imagem de skin, ou com um dos *Modelos*. Passar o mouse sobre um ponto de partida o mostra no personagem, e os jogadores carregados ficam na lista. A skin que você estava editando fica em *Minhas skins*.

### Melhorias
- As camadas agora podem ficar em qualquer ordem, um chapéu por baixo do cabelo, por exemplo: elas não são mais agrupadas por parte do corpo. Suas skins salvas continuam exatamente iguais.
- Um novo elemento ou traje agora entra logo acima da camada selecionada, em vez de ir sempre para o topo. Sem nenhuma camada selecionada, ele ainda vai para o topo.
- Escolher um dos *Modelos* agora cria uma nova skin em *Minhas skins*, com o nome do modelo. A skin que você estava editando fica como estava.
- Um painel recolhido agora mostra o nome ao longo de uma barra fina. Clique em qualquer ponto da barra para abri-lo de novo.
- A biblioteca mostra cada item uma vez em vez de quatro, e o editor usa muito menos memória quando *Modelos* está aberto.
- Passar o mouse sobre uma skin em *Modelos* ou *Minhas skins* agora a mostra no personagem, com as camadas ao lado. Os dois agora abrem à esquerda em vez de sobre o personagem, que você ainda pode girar e ampliar.
- Os campos de texto agora aceitam texto colado.
- O editor agora lembra o seu *Fundo* e permite escolhê-lo também pelo menu principal.
- O editor está mais fácil de ler: nomes, categorias e configurações agora aparecem até duas vezes maiores, e o editor cresce com a sua janela.
- Todas as categorias da biblioteca agora ficam em uma única lista ao lado dos elementos, a um clique, em vez de em dois menus.
- As barras de opacidade, matiz, saturação e brilho agora ocupam uma linha cada, o que deixa mais espaço para as camadas. Clique com o botão direito em uma barra para redefini-la.
- As bordas que você arrasta para redimensionar a *Biblioteca* e as *Camadas* agora mostram uma pequena alça. Ela cresce sob o ponteiro, e o cursor vira uma seta dupla.

### Correções
- Corrigidos os campos de texto do editor que ignoravam tudo o que você digitava: a busca da biblioteca, o nome de uma skin ou de uma exportação e o código da cor. (Minecraft 26.3 e mais recentes.)
- Corrigida a busca da biblioteca que não achava nomes com acento até o servidor responder: digitar `chatains` encontra "Châtains" na hora.
- Corrigidos *Desfazer* e *Refazer*, que deixavam o painel *Camadas* como estava: configurações ou cores alteradas logo depois podiam se perder.
- Corrigido *Desfazer*, que continuava cinza depois de ocultar uma camada ou mover um controle deslizante.
- Corrigidas nove cores que mostravam um nome interno, como `icing` ou `web`, em vez de um rótulo nas configurações de cor, nas peças das coleções Halloween, Natal e Deep freeze.
- Corrigidos os créditos das skins padrão do Minecraft, como Steve e Alex, que diziam que elas não são publicadas aqui.
- Corrigida a busca da biblioteca que deixava resultados de fora quando havia mais de 500.
- Corrigida a prévia de um item ou de um traje que sumia quando você voltava o mouse para o anterior.
- Corrigidos os tons de pele que escondiam as roupas enquanto você passava o mouse sobre eles na biblioteca.
- Corrigidos os controles sobrepostos ou ausentes em volta da prévia em janelas pequenas.
- Corrigida a Escala da interface, que voltava ao valor errado depois de redimensionar a janela com o editor aberto.
- Corrigidos os textos do editor que apareciam através das janelas dele, como *Fundo* sobre *Salvar um avatar*. (Minecraft 1.21.5 e anteriores.)
- Corrigido o botão *+* das *Camadas*, que não fazia nada quando a *Biblioteca* já estava aberta: agora ele adiciona uma camada de desenho vazia acima da selecionada e mostra a textura para desenhar.

## 0.6.0 — 2026-12-26

### Novidades
- Adicionado suporte ao Minecraft 26.4 e 26.4.1, no Fabric, Quilt, NeoForge e Forge.

### Correções
- Corrigidos uma tela de aviso antes do menu principal e os textos e o botão de menu do mod ausentes em algumas versões do Minecraft. (Forge.)
- Corrigido o travamento do jogo ao carregar o mod. (Forge no Minecraft 1.20.6.)
- Corrigido o Quilt, que se recusava a carregar o mod. (Minecraft 26.1 e mais recentes.)

## 0.5.0 — 2026-10-01

### Novidades
- Adicionado suporte ao Quilt, em todas as versões do Minecraft suportadas.
- Adicionado suporte ao Forge, em todas as versões do Minecraft suportadas.
- Adicionado suporte a todas as versões do Minecraft da 1.20 à 26.3.

## 0.4.1 — 2026-09-30

### Novidades
- O mod agora também está no CurseForge: cada versão estável é publicada lá, além do Modrinth.

## 0.4.0 — 2026-09-30

### Novidades
- Adicionado suporte ao NeoForge, em todas as versões do Minecraft suportadas.
- Adicionado suporte ao Minecraft 1.21.10, 26.1 e 26.3.

### Correções
- Corrigido o editor, que ignorava os cliques com o botão esquerdo. (Minecraft 26.3.)

## 0.3.0 — 2026-09-29

### Melhorias
- Suas skins salvas agora ficam no seu computador e não são mais compartilhadas entre máquinas.

## 0.2.0 — 2026-09-29

### Novidades
- Adicionado um botão *Skin Creator* ao menu principal e ao menu de pausa. Ele fica quadrado em telas pequenas.
- Adicionado o salvamento automático: seu projeto em andamento ainda está lá quando você reabre o editor.
- Adicionadas as opções de renomear e duplicar em *Minhas skins*, que agora mantém uma única entrada por projeto.
- Adicionado um botão *Copiar* aos créditos da skin, que agora explicam em palavras simples quem creditar.
- Adicionado o som de clique do jogo aos botões do editor.

### Melhorias
- A janela *Exportar* agora oferece primeiro aplicar a skin à sua conta e a envia em segundo plano.
- Abrir a janela *Modelos iniciais* não faz mais o jogo engasgar.
- O catálogo carrega mais rápido, usa menos dados e é lembrado entre uma abertura e outra do jogo.
- A visualização agora é escolhida ao lado da câmera e da pose, e o botão que balançava seu braço na visão dentro do jogo não existe mais.

### Correções
- Corrigidas as prévias de trajes mostradas na skin rosa padrão. Um traje sob o mouse agora aparece sobre a skin que você está editando.
- Corrigidas as camadas cujas cores não podiam ser alteradas no painel *Camadas*.
- Corrigido o botão de excluir em *Minhas skins*, que abria a skin em vez de excluí-la. Agora ele pede confirmação antes.
- Corrigida uma camada que piscava no personagem depois que o ponteiro saía da linha dela.
- Corrigida a imagem de uma skin em *Minhas skins*, que não mudava depois que você editava a skin.
- Corrigido o título da categoria repetido acima de uma categoria única na biblioteca.
