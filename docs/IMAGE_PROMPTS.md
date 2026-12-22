# LingoTrack: по каким описаниям созданы картинки

К каждой сцене добавлялась общая часть, она держит единый стиль:

```text
Premium soft 3D editorial illustration, smooth matte clay render with rounded geometry and gentle gradients. Bright high-key studio scene on one seamless empty background, almost white with a faint cool tint, hex #F5F7FD, neutral white light. Every object keeps its own natural clean color. Where blue is named it is periwinkle blue hex #5574E8, violet is hex #927BE8, mint is hex #78CFB4. Diffused light from the upper left, subtle realistic soft contact shadow. Clean centered composition with generous empty space around the subject, everything fully inside the frame. Calm, refined, modern. All surfaces are plain and unmarked, without letters, numbers or logos.
```

К сценам с людьми добавлялась ещё одна фраза. Без неё часть турецких картинок (номер 51) получила синие лица, такие картинки нарисованы заново:

```text
Every person has a natural human skin tone and a natural hair color; only clothes and objects are tinted.
```

Номер (`seed`) нужен, чтобы получить ту же картинку ещё раз. Как запускать: [руководство](ASSET_GENERATION_GUIDE.md#3-как-создать-или-заменить-картинку). Этот же список для скриптов: [image-library.tsv](../tools/image-library.tsv).

## Как описывать сцену

- Один главный предмет или одно действие. Мелочей не больше двух: на карточке они не видны.
- У предмета указан материал и цвет. Синий, фиолетовый и мятный — для вещей и одежды; еда, животные и кожа людей — естественного цвета.
- Глагол — человек в середине действия. Эмоция — лицо крупно. Выражение — сцена, в которой его говорят.
- Слова «буква», «цифра», «вывеска» в сцене не нужны: модель попробует их нарисовать.
- Одно понятие в трёх языках описано по-разному, чтобы картинки не повторялись.

## Главные экраны

| Картинка | Номер | Сцена |
|---|:-:|---|
| `hero-learning` | 51 | A generous language learning still life that fills the right two thirds of a wide picture. A large open notebook with a blue cover lies in front, five blank paper cards with simple abstract shapes in blue, violet and mint rise from it in a lively arc, two big rounded plain speech bubbles, blue and violet, float above, a stack of four thick books and a small green potted plant stand behind. The left third of the picture is quiet empty space. |
| `illustration-vocabulary` | 22 | An open cool white card-index drawer filled with neat upright rounded paper cards that have blue, violet and mint tabs. One blank card is lifted slightly above the others. |
| `illustration-flashcards` | 21 | Three thick rounded rectangular flashcards with equal straight edges and soft corners, completely blank. The large blue one in front floats upright and is turned slightly to the side, so its thick mint edge is visible. A violet card stands behind it on the left and a mint card behind it on the right. One thin curved white arrow circles the front card and shows that it turns over. |
| `illustration-practice` | 21 | Two large puzzle pieces, one blue and one violet, standing side by side and about to lock together, with a small gap between them. A mint pencil and one small blank paper card lie in front of them. |
| `illustration-review` | 22 | Exactly five rounded open boxes in one row like ascending stairs, each box taller than the one before from left to right. Colors from left to right: violet, light violet, blue, light blue, mint. A few blank white paper cards stick out of the boxes and one blank card jumps in an arc to the next box. |
| `empty-vocabulary` | 22 | One open notebook with a blue cover and completely blank cool white pages. A short violet pencil rests beside it and one small blank paper card hovers above the pages. Quiet and inviting. |
| `empty-review` | 21 | A neat finished stack of blank rounded paper cards tied with a mint ribbon bow, next to a small cool white cup on a saucer. The feeling of finished work and rest. |
| `illustration-achievements` | 32 | One big shiny award medal in the center, hanging from a wide violet ribbon with two folded ends: a thick round mint disc with a periwinkle blue rim and one raised smooth white star in the middle of the disc. A low stack of two blue books lies behind it on the right. |

## Категории

| Картинка | Номер | Сцена |
|---|:-:|---|
| `travel` | 21 | An open blue travel suitcase with folded violet and mint clothes inside, a folded paper map made of a few large plain color shapes and a small round compass next to it. |
| `food` | 21 | A round cool white plate with two slices of bread and a soft red apple, next to a small blue bowl of soup with a spoon and a mint folded napkin. |
| `home` | 21 | A cozy living room corner: a rounded blue armchair with a violet cushion, a tall floor lamp with a cool white shade, a small side table and a green potted plant, on a round mint rug. |
| `nature` | 21 | A miniature landscape: two soft mint hills with three rounded trees, a calm blue stream flowing between them, three smooth stones and a pale violet mountain behind. |
| `education` | 22 | A blue graduation cap with a violet tassel resting on a stack of three thick books in mint, violet and cool white. One pencil and a small globe without labels stand beside the stack. |
| `technology` | 22 | An open laptop with a plain glowing violet to blue gradient screen, a wireless mouse, a small smartphone with a plain blank screen and a mint smart speaker. |
| `people` | 22 | Three friendly stylized clay people of different heights standing close together as friends: simple smooth faces with small calm smiles, one in a blue sweater, one in a violet dress, one in a mint jacket, shown from the waist up. |
| `emotions` | 21 | Three smooth rounded spheres with minimal elegant faces standing in a row: a blue one with a happy smile, a violet one calm with closed eyes, a mint one surprised with a small round mouth. |
| `transport` | 21 | A rounded blue city bus and a sleek violet and white train side by side on a gently curved pale road and rail, with two small mint trees behind them. |
| `work` | 21 | A tidy office desk scene: a closed violet briefcase, a mint desk lamp, a neat stack of blank papers with a blue binder clip, and a pen. |
| `communication` | 21 | Two large overlapping rounded speech bubbles, one blue and one violet, both plain and empty, with a white paper envelope with a mint seal and a small paper plane flying beside them. |
| `everyday-life` | 21 | Everyday objects arranged with care: a violet paper shopping bag with a loaf of bread and green leaves sticking out, a ring with two keys, a folded blue umbrella and a mint water bottle. |
| `family` | 51 | A stylized clay family portrait: grandmother, father, mother and a small child standing close together with warm smiles, simple clothes in blue, violet and mint, shown from the waist up. |
| `university` | 51 | A small modern campus scene: a white building with tall windows and a blue roof, a clock tower without numerals, a path with two round mint trees and a bench. |
| `animals` | 51 | Three friendly animals side by side: a small brown puppy, a white rabbit and a blue parrot standing on a little mint patch of grass. |
| `health` | 51 | A soft blue stethoscope curled around a glossy red heart, with a small white first-aid box and a mint leaf beside it. |
| `weather` | 51 | A golden sun peeking from behind a white cloud with three blue raindrops below it, and a small violet lightning bolt beside the cloud. |
| `clothing` | 51 | A wooden clothes rail with three hangers: a blue T-shirt, a violet dress and a mint jacket, a pair of white sneakers stands below. |
| `shopping` | 51 | A small shopping trolley in blue wire filled with colourful fruit, a milk bottle and a violet gift box. |
| `time` | 51 | A large elegant hourglass with violet sand in a blue frame next to a small round mint alarm clock without numerals. |

## Картинки для своих слов

| Картинка | Номер | Сцена |
|---|:-:|---|
| `apple` | 21 | A single glossy soft red apple with a short stem and one mint green leaf. |
| `book` | 22 | A single thick closed hardcover book standing upright at a three-quarter angle, plain blue cover without any marks, cool white pages and a violet ribbon bookmark. |
| `bicycle` | 22 | A single complete city bicycle seen exactly from the side: two equal wheels with thin spokes, blue frame, violet saddle, curved handlebar, pedals, chain and a mint front basket. |
| `cat` | 22 | A single elegant sitting cat with smooth cool white fur and soft blue-grey patches, green eyes, small pink nose, tail curled around its paws. |
| `house` | 21 | A single small two-storey house with cool white walls, a blue pitched roof, a violet front door, rounded windows, a chimney and two small mint bushes. |
| `computer` | 21 | A single desktop computer: a large monitor with a plain blue to violet gradient screen on a cool white stand, a slim keyboard with blank keys and a mouse in front. |
| `headphones` | 22 | A single pair of large over-ear wireless headphones standing upright, blue headband, violet ear cups with soft cool white cushions. |
| `car` | 21 | A single compact modern car in soft blue with rounded shape, cool white roof, dark windows and a blank licence plate, three-quarter front view. |
| `coffee` | 21 | A single violet cup of coffee on a cool white saucer, dark brown coffee with light foam inside, a gentle wisp of steam and two coffee beans on the saucer. |
| `flower` | 22 | A single large flower with layered rounded violet petals and a soft yellow center, on a green stem with two mint leaves. |
| `airplane` | 42 | A single small passenger airplane with a warm white body, blue tail and violet belly in gentle upward flight above two soft rounded clouds, three-quarter side view. |
| `student` | 22 | A single stylized clay university student, adult, with short dark hair and a calm friendly smile, wearing a blue hoodie and a violet backpack, holding two books against the chest, shown from the waist up. |
| `telephone` | 21 | A single modern smartphone standing upright at a slight angle, thin cool white frame, plain blank violet to blue gradient screen. |
| `clock` | 22 | A single round wall clock with a thick blue rim, a cool white face with twelve simple evenly spaced small dots instead of numerals, and two violet hands showing ten past ten. |
| `tree` | 22 | A single full tree with a soft rounded mint green crown made of several smooth leafy volumes and a warm brown trunk, on a small round patch of grass. |
| `backpack` | 22 | A single school backpack standing upright, soft violet fabric, blue front pocket with a zipper, mint zipper pulls, top handle and padded straps. |

## Турецкие слова

<details>
<summary>Показать 128 сцен</summary>

| Картинка и слово | Номер | Сцена |
|---|:-:|---|
| `uyanmak` uyanmak | 51 | A stylized clay person in violet pajamas sitting up in a cozy bed with a blue blanket and stretching both arms up with a happy yawn, soft morning light. |
| `semsiye` şemsiye | 51 | A single open umbrella with alternating blue and violet panels and a curved mint handle, standing on its edge. |
| `havlu` havlu | 51 | Three fluffy folded bath towels in blue, violet and mint stacked neatly, the top one slightly unfolded. |
| `temizlemek` temizlemek | 52 | A stylized clay woman with brown hair and a blue apron wiping a window with a violet cloth, seen from the front with a friendly smile, a mint bucket with soap bubbles stands on the floor. |
| `tarak` tarak | 51 | A single large violet hair comb with even rounded teeth lying at a gentle angle. |
| `erken` erken | 51 | A sleepy small rooster with a red comb standing on a wooden fence in front of a soft orange sun that is just rising over a mint hill. |
| `simit` simit | 51 | A single golden brown ring-shaped simit bread densely covered with sesame seeds, lying on a small blue plate. |
| `cay` çay | 51 | A small tulip-shaped glass of clear red-brown tea on a white saucer with a tiny spoon and two sugar cubes, gentle steam. |
| `peynir` peynir | 51 | A block of white feta cheese with two slices cut off on a small wooden board, with a sprig of green mint. |
| `zeytin` zeytin | 51 | A small violet bowl full of shiny green and black olives with an olive branch beside it. |
| `elma` elma | 51 | A woven basket filled with several red and green apples, one red apple lies in front of the basket. |
| `baklava` baklava | 51 | Four diamond-shaped pieces of golden layered baklava pastry topped with bright green crushed pistachio on a round blue plate. |
| `pisirmek` pişirmek | 52 | A stylized clay man with dark hair and a mint apron stirring a blue cooking pot on a stove with a wooden spoon, steam rising. |
| `aci` acı | 51 | Three glossy bright red chili peppers with green stems and a tiny playful flame above them. |
| `ev` ev | 51 | A traditional Ottoman style wooden house with a projecting upper floor, cool white walls, blue window frames and a low red tiled roof. |
| `kapi` kapı | 51 | A single violet front door slightly open in a white door frame, with a round brass handle and a blue doormat. |
| `hali` halı | 51 | A partly rolled out woven carpet with a simple geometric pattern in blue, violet and cream and short fringes at the edge. |
| `yastik` yastık | 51 | Two plump soft pillows, one mint and one violet, leaning on each other. |
| `balkon` balkon | 51 | A small white balcony with a blue railing, two chairs, a tiny round table and flower pots with pink flowers. |
| `mutfak` mutfak | 51 | A compact modern kitchen corner with blue cupboards, a white worktop, an oven, a sink and hanging violet pans. |
| `sandalye` sandalye | 51 | A single simple wooden chair with a blue seat cushion, three-quarter view. |
| `aile` aile | 52 | A stylized clay family of four having a picnic on a blue blanket: a mother with long brown hair, a father with black hair and a beard, a girl and a boy with brown hair, warm peach skin, smiling, with a small basket. |
| `anne` anne | 51 | A stylized clay mother with long dark hair in a violet dress holding the hand of her small child in a mint shirt, both smiling. |
| `dede` dede | 51 | A stylized clay grandfather with white hair, a white moustache, round glasses and a blue cardigan sitting in an armchair with a book. |
| `bebek` bebek | 51 | A stylized clay baby in a mint bodysuit sitting on the floor and holding a violet rattle, big smile. |
| `kardes` kardeş | 51 | A stylized clay girl and a slightly smaller boy with the same curly brown hair standing side by side with arms around each other, matching striped blue shirts. |
| `evlenmek` evlenmek | 51 | A stylized clay bride in a white wedding dress with flowers and a groom in a dark blue suit standing hand in hand under a small flower arch. |
| `komsu` komşu | 52 | Two stylized clay neighbours talking over a low white garden fence, an elderly man in a blue sweater holds a watering can, a young woman in a violet dress waves. |
| `misafir` misafir | 51 | A stylized clay guest in a blue coat standing at an open door with a bouquet of flowers and a wrapped box of sweets. |
| `cocuk` çocuk | 51 | A stylized clay child in a mint T-shirt and blue shorts happily sliding down a small violet playground slide. |
| `yasli` yaşlı | 51 | A stylized clay elderly woman with grey hair in a bun, leaning on a wooden walking stick, violet shawl, kind smile. |
| `kalabalik` kalabalık | 52 | A dense crowd of about twelve stylized clay people with different hair and friendly faces, in blue, violet and mint clothes, standing closely together, seen slightly from above. |
| `birlikte` birlikte | 52 | Two stylized clay boys building one tall tower of wooden blocks together, each placing a block, both smiling. |
| `kitap` kitap | 51 | An open thick book lying flat with blank cream pages, a violet ribbon and a pair of round reading glasses on top. |
| `okumak` okumak | 51 | A stylized clay young woman sitting cross-legged on a large violet cushion and reading an open blue book. |
| `silgi` silgi | 52 | A school eraser: a flat rectangular rubber block, one end blue and the other end white, lying on a sheet of paper next to a yellow pencil, with small rubber crumbs and a half erased pencil line. |
| `sozluk` sözlük | 51 | A very thick closed book with coloured index tabs along the side of the pages and a small magnifying glass leaning on it, plain violet cover. |
| `tahta` tahta | 51 | An empty dark green classroom blackboard on a wooden stand with two pieces of chalk and a sponge on its ledge. |
| `ogrenmek` öğrenmek | 51 | A stylized clay young man at a desk with an open book and a glowing yellow light bulb floating above his head, pleased smile. |
| `universite` üniversite | 51 | A classical university building with white columns, a triangular roof, wide steps and two small round trees. |
| `kutuphane` kütüphane | 51 | Two tall bookshelves filled with colourful books, with a wooden ladder leaning on them and a small reading table with a lamp. |
| `sinav` sınav | 51 | A blank answer sheet with rows of small empty circles, some filled in blue, with a pencil lying on it and a round stopwatch beside it. |
| `yurt` yurt | 51 | A small student dormitory room with a bunk bed with violet and blue blankets, a desk, a chair and a backpack on the floor. |
| `mezuniyet` mezuniyet | 51 | Three stylized clay graduates in blue gowns throwing their square caps into the air with joy. |
| `laboratuvar` laboratuvar | 51 | A stylized clay scientist in a white lab coat and safety goggles holding a test tube with mint liquid above a table with glassware. |
| `telefon` telefon | 52 | A hand of a stylized clay person with a natural peach skin tone and a blue sleeve holding a modern smartphone with a plain glowing blue screen. |
| `bilgisayar` bilgisayar | 51 | A desktop computer tower with a soft violet light strip next to a wide monitor with a plain mint screen. |
| `kulaklik` kulaklık | 51 | Two small white wireless earbuds lying next to their open rounded blue charging case. |
| `sarj-aleti` şarj aleti | 51 | A white phone charger plug with a neatly coiled blue cable, small green glowing dot on the plug. |
| `yazici` yazıcı | 51 | A compact white and blue office printer with a blank sheet of paper coming out of it. |
| `indirmek` indirmek | 51 | A soft white cloud with a thick blue arrow pointing straight down from it into an open violet folder. |
| `deniz` deniz | 51 | Soft rounded turquoise sea waves with white foam reaching a small strip of golden sand with one seashell. |
| `dag` dağ | 51 | A single high blue-grey mountain with a white snowy peak and small green pine trees at its foot. |
| `lale` lale | 51 | Three elegant tulips in red, violet and yellow with smooth green leaves. |
| `orman` orman | 51 | A dense cluster of tall dark green pine trees with a narrow path leading between them. |
| `ay` ay | 51 | A large glowing pale yellow crescent moon resting on a small violet cloud with three tiny stars. |
| `yaprak` yaprak | 51 | A single large bright green leaf with clear veins and one drop of water on it. |
| `gol` göl | 51 | A calm round blue lake with a small wooden pier and reeds, surrounded by soft mint hills. |
| `kedi` kedi | 51 | An orange tabby cat curled up and sleeping on a white window sill next to a small flower pot. |
| `kaplumbaga` kaplumbağa | 51 | A single friendly green turtle with a rounded patterned mint shell walking on sand. |
| `marti` martı | 51 | A white seagull with grey wings spread wide flying above small blue waves. |
| `kelebek` kelebek | 51 | A single butterfly with large blue and violet wings sitting on a yellow daisy. |
| `at` at | 51 | A single brown horse with a dark mane standing in profile on a patch of grass. |
| `ari` arı | 51 | A single round friendly bee with yellow and black stripes and transparent wings hovering next to a piece of golden honeycomb. |
| `balik` balık | 51 | A round glass fishbowl with one bright orange goldfish, clear water, white pebbles and a green water plant. |
| `bavul` bavul | 51 | An upright hard-shell violet travel suitcase with four wheels and an extended handle. |
| `pasaport` pasaport | 51 | A plain dark blue passport booklet with a simple golden globe shape on the cover and a paper ticket sticking out of it. |
| `harita` harita | 51 | An unfolded paper map with plain green and blue areas, a dotted route and one large red location pin standing on it. |
| `otel` otel | 51 | A hotel reception desk in blue and white with a golden desk bell, a room key with a violet tag and a small plant. |
| `sicak-hava-balonu` sıcak hava balonu | 51 | A large striped blue, violet and white hot-air balloon with a wicker basket floating above pale cone-shaped rock formations. |
| `kopru` köprü | 51 | A long elegant white suspension bridge with two tall towers over calm blue water. |
| `bisiklet` bisiklet | 51 | A stylized clay young person with a mint helmet riding a blue bicycle, seen from the side. |
| `vapur` vapur | 51 | A classic white passenger ferry with a yellow and black funnel and two decks of windows sailing on blue water. |
| `dolmus` dolmuş | 51 | A small rounded light blue passenger minibus with large windows and an open sliding door, side view. |
| `tramvay` tramvay | 51 | A small nostalgic red and white tram on curved rails with an overhead cable. |
| `ucak` uçak | 51 | View from below of a white airplane with violet wing tips crossing a pale blue sky and leaving a thin white trail. |
| `trafik-isigi` trafik ışığı | 52 | A traffic light on a short pole with a dark grey housing and three round lamps one above the other: the top lamp glowing bright red, the middle lamp yellow, the bottom lamp green. |
| `hizli` hızlı | 51 | A running brown rabbit stretched in a long leap with three smooth speed lines behind it. |
| `muhendis` mühendis | 51 | A stylized clay woman engineer with a white safety helmet and a blue vest holding a rolled drawing and a pair of compasses. |
| `asci` aşçı | 51 | A stylized clay chef in a tall white hat and a white jacket with a violet neckerchief proudly holding a covered silver dish. |
| `toplanti` toplantı | 52 | Four stylized clay colleagues sitting around an oval white table with laptops and cups, one is speaking. All have warm peach skin; two have dark brown hair, one has black hair, one has red hair; blue, violet and mint shirts. |
| `calismak` çalışmak | 51 | A stylized clay man in a blue shirt typing on a laptop at an office desk with a mint lamp and a cup. |
| `balikci` balıkçı | 51 | A stylized clay fisherman in a yellow raincoat sitting in a small blue wooden boat with a fishing rod. |
| `marangoz` marangoz | 51 | A stylized clay carpenter in a violet apron sawing a wooden plank on a workbench, curled wood shavings on the floor. |
| `ilac` ilaç | 51 | A small white medicine bottle with a blue cap and several violet and white capsules in front of it. |
| `doktor` doktor | 51 | A stylized clay male doctor in a white coat with a blue stethoscope around his neck, holding a clipboard with a blank sheet. |
| `kosmak` koşmak | 51 | A stylized clay woman in sports clothes and blue running shoes jogging, side view, one small tree behind her. |
| `yuzmek` yüzmek | 52 | A stylized clay swimmer with a violet swimming cap and goggles swimming front crawl in a rounded block of clear blue water, head and one raised arm above the surface, white splashes around. |
| `uyumak` uyumak | 51 | A stylized clay person sleeping peacefully under a thick violet blanket, head on a white pillow, small moon lamp beside the bed. |
| `bas-agrisi` baş ağrısı | 52 | A stylized clay man with short brown hair and a blue shirt holding his head with both hands, eyes closed and eyebrows pressed together in pain, a few small red lines radiate above his head. |
| `mutlu` mutlu | 51 | A stylized clay girl jumping with both arms up and a wide happy smile, small confetti pieces around her. |
| `uzgun` üzgün | 52 | A stylized clay boy with warm peach skin, brown hair, a violet shirt and blue trousers sitting on a step with his chin in his hands and a sad face, a small grey rain cloud above him. |
| `saskin` şaşkın | 52 | Close-up of a stylized clay man with short dark hair and a blue shirt, raised eyebrows, wide round eyes and an open mouth, both palms turned up in surprise. |
| `kizgin` kızgın | 52 | A stylized clay man with black hair, a moustache and a violet shirt, reddened cheeks, frowning eyebrows and crossed arms, two small puffs of steam near his ears. |
| `yorgun` yorgun | 51 | A stylized clay woman in office clothes sinking into a blue armchair with half closed eyes, her bag dropped on the floor. |
| `gulmek` gülmek | 52 | Two stylized clay friends laughing loudly together, warm peach skin, one with curly black hair and a blue shirt holds his belly, the other with blond hair and a mint shirt wipes a tear of joy. |
| `gunes` güneş | 51 | A single large bright golden yellow sun ball with short rounded rays. |
| `yagmur` yağmur | 51 | A soft grey-blue cloud with many falling blue raindrops and small ripples on the ground below. |
| `kar` kar | 51 | A cheerful snowman with a carrot nose, a violet scarf and a blue hat standing in fresh snow. |
| `ruzgar` rüzgâr | 51 | A row of three white wind turbines on a mint hill with curved white wind lines flowing past them. |
| `bulut` bulut | 51 | A single big fluffy white cloud with soft round volumes and a pale blue shadow side. |
| `gokkusagi` gökkuşağı | 52 | A complete rainbow arch with seven clear smooth colour bands from the outside to the inside: red, orange, yellow, green, light blue, dark blue and violet. Both ends rest on small white clouds. |
| `ayakkabi` ayakkabı | 51 | A pair of classic brown leather lace-up shoes standing side by side. |
| `atki` atkı | 51 | A long knitted scarf with blue and white stripes and fringes, loosely looped. |
| `gomlek` gömlek | 51 | A light blue long-sleeved button-up shirt on a wooden hanger. |
| `elbise` elbise | 51 | An elegant long violet evening dress displayed on a white tailor's mannequin. |
| `corap` çorap | 51 | A pair of mint socks with white dots hanging on a clothesline with two wooden pegs. |
| `terlik` terlik | 51 | A pair of soft cozy blue house slippers with fluffy white lining, seen from above at an angle. |
| `pazar` pazar | 51 | A street market stall with a striped blue and white awning and wooden crates full of tomatoes, oranges, aubergines and peppers. |
| `sepet` sepet | 51 | An empty blue plastic shopping basket with two folding handles. |
| `ucuz` ucuz | 51 | A clay piggy bank in violet with one small coin next to a blank mint price tag on a string. |
| `hediye` hediye | 51 | A single square gift box in mint wrapping paper with a large violet ribbon bow. |
| `satin-almak` satın almak | 51 | A stylized clay young woman leaving a small shop with two full paper shopping bags in blue and violet, smiling. |
| `cuzdan` cüzdan | 51 | An open brown leather wallet with two blank cards and a few green banknotes without any print sticking out. |
| `merhaba` Merhaba! | 51 | A stylized clay young man in a blue sweater with a friendly smile raising one hand to greet, a plain empty violet speech bubble beside him. |
| `hos-geldiniz` Hoş geldiniz! | 51 | A stylized clay host couple standing in an open doorway with arms opened wide to welcome, warm light behind them. |
| `afiyet-olsun` Afiyet olsun! | 51 | A round dining table seen from above at an angle with several small plates of Turkish breakfast: tomatoes, cucumber, cheese, olives, eggs and bread. |
| `gecmis-olsun` Geçmiş olsun! | 51 | A stylized clay woman bringing a bowl of soup and flowers to a friend who lies in bed with a scarf around the neck. |
| `kolay-gelsin` Kolay gelsin! | 52 | A stylized clay street cleaner in a mint uniform and cap, warm peach skin and a black moustache, smiling and holding a broom, while a passer-by with brown hair and a violet coat waves to him. |
| `konusmak` konuşmak | 52 | Two stylized clay women sitting on a mint bench and talking, one with long black hair and a blue coat, one with short red hair and a violet coat, warm peach skin, plain empty blue and violet speech bubbles above them. |
| `mektup` mektup | 51 | A handmade paper envelope with a red wax seal and a dark feather pen beside it. |
| `saat` saat | 51 | A classic wristwatch with a brown leather strap and a plain white face with two hands and no numerals. |
| `takvim` takvim | 51 | A desk calendar with a blank grid of empty squares, one square is marked with a red circle, violet binding on top. |
| `gece` gece | 51 | A small sleeping town with glowing windows under a deep dark blue sky with stars and a full moon. |
| `sabah` sabah | 51 | An open window with light white curtains, bright morning sun outside and a cup of coffee on the window sill. |
| `uc` üç | 51 | Exactly three round balloons on strings side by side: one blue, one violet and one mint. |
| `yarim` yarım | 51 | Exactly one half of a fresh yellow lemon with its juicy cut side facing the viewer. |
| `yavas` yavaş | 51 | A single snail with a violet spiral shell slowly crawling along a smooth mint leaf. |

</details>

## Русские слова

<details>
<summary>Показать 128 сцен</summary>

| Картинка и слово | Номер | Сцена |
|---|:-:|---|
| `klyuch` ключ | 51 | A single old-fashioned golden key with a round head and a small violet ribbon tied to it. |
| `zerkalo` зеркало | 51 | A single oval standing mirror in a violet frame with a smooth empty reflecting surface. |
| `mylo` мыло | 51 | A single pink oval bar of soap in a blue dish with many shiny soap bubbles around it. |
| `umyvatsya` умываться | 52 | A stylized clay young woman in long-sleeved violet pyjamas standing behind a white bathroom sink and washing her face with both hands full of water, a blue towel on her shoulder. Warm peach skin and dark brown hair. |
| `ubirat` убирать | 51 | A stylized clay man pushing a mint vacuum cleaner over a round violet rug in a living room. Light olive skin and black hair. |
| `svecha` свеча | 51 | A single thick cream candle with a warm flame in a small blue ceramic holder. |
| `borshch` борщ | 51 | A deep white bowl of dark red beetroot soup with a spoon of white sour cream and green dill on top. |
| `bliny` блины | 51 | A tall stack of thin golden round pancakes on a blue plate with a small jar of red jam next to it. |
| `hleb` хлеб | 51 | A round loaf of dark rye bread with a crisp crust and two cut slices on a wooden board. |
| `moloko` молоко | 51 | A clear glass bottle of white milk and a full glass of milk beside it. |
| `yabloko` яблоко | 51 | One green apple cut in half with visible white flesh and seeds, next to a whole green apple. |
| `myod` мёд | 51 | A round glass jar of golden honey with a wooden honey dipper dripping honey. |
| `arbuz` арбуз | 51 | A large striped green watermelon with one big juicy red slice with black seeds in front of it. |
| `pit` пить | 51 | A stylized clay boy drinking water from a tall clear glass, eyes closed, blue T-shirt, shown from the waist up. Warm beige skin and light brown hair. |
| `sladkiy` сладкий | 51 | A round spiral lollipop in violet and white and a few colourful wrapped candies around it. |
| `kvartira` квартира | 51 | An isometric cutaway view of a small flat from above with a bedroom, a kitchen and a living room, tiny furniture in blue, violet and mint. |
| `okno` окно | 51 | A single closed white window with four glass panes, violet curtains on both sides and a pot of flowers on the sill. |
| `kreslo` кресло | 51 | A single plump violet armchair with wooden legs and a folded mint blanket over one arm. |
| `lampa` лампа | 51 | A single table lamp with a round blue base and a glowing cream shade. |
| `krovat` кровать | 51 | A single wooden double bed with white pillows and a neatly made blue blanket, nobody in it. |
| `chaynik` чайник | 51 | A shiny rounded mint kettle with a wooden handle on a small stove flame, steam coming from the spout. |
| `holodilnik` холодильник | 51 | A tall retro light blue refrigerator with its door open, showing fruit, milk and vegetables on the shelves. |
| `semya` семья | 51 | A large stylized clay family of six of three generations sitting around a dinner table and smiling. Warm peach skin, brown and black hair. |
| `babushka` бабушка | 51 | A stylized clay grandmother with white hair, glasses and a violet apron holding a tray of fresh small pies. Warm peach skin. |
| `papa` папа | 51 | A stylized clay father with a short beard carrying a laughing small son on his shoulders. Natural peach and brown skin, black and light brown hair. |
| `sestra` сестра | 51 | Two stylized clay sisters, an older one braiding the long hair of the younger one, violet and mint dresses. Warm peach skin. |
| `bliznetsy` близнецы | 51 | Two identical stylized clay toddlers with the same red hair, same round faces and same mint dungarees standing next to each other. Warm peach skin. |
| `obnimat` обнимать | 51 | A stylized clay mother kneeling and warmly hugging her little daughter, both with closed eyes and smiles. Natural peach and brown skin, black and light brown hair. |
| `drug` друг | 51 | Two stylized clay young men giving each other a high five, one in blue, one in violet. Warm peach skin, brown and black hair. |
| `malchik` мальчик | 52 | A stylized clay boy of about eight with short blond hair, a mint shirt and shorts holding a round white and blue football with a classic pattern of patches. Warm peach skin. |
| `hudozhnik` художник | 51 | A stylized clay painter with a violet beret holding a colour palette and painting an abstract blue landscape on an easel. Warm brown skin and black hair. |
| `muzykant` музыкант | 51 | A stylized clay musician sitting on a stool and playing an acoustic guitar, two small plain music notes in the air. Warm peach skin and dark brown hair. |
| `znakomitsya` знакомиться | 51 | Two stylized clay adults shaking hands and smiling at each other for the first time, one in a blue jacket, one in a violet dress. Warm beige and olive skin, dark brown and blond hair. |
| `vmeste` вместе | 52 | Four people of different natural skin tones, light, olive and brown, stacking their hands on top of each other in the centre, seen from above, sleeves in blue, violet, mint and white. |
| `kniga` книга | 51 | A neat row of five upright books in different colours between two violet bookends, one book leaning. |
| `karandash` карандаш | 51 | A single sharpened yellow pencil with a pink eraser end and a few wood shavings. |
| `pisat` писать | 51 | Close-up of a stylized clay hand holding a blue fountain pen above a blank sheet of paper and drawing a simple wavy line. Warm peach skin. |
| `tetrad` тетрадь | 51 | A thin closed school exercise book with a plain mint cover and a second open one with empty ruled pages. |
| `lineyka` линейка | 51 | A transparent blue ruler with simple evenly spaced tick marks and a violet triangle ruler next to it, no numerals. |
| `shkola` школа | 51 | A friendly two-storey yellow school building with a blue roof, a round clock without numerals above the door and a small yard. |
| `student` студент | 51 | A stylized clay young woman with curly hair, glasses and a mint scarf holding a laptop and folders, violet jacket, shown from the waist up. Warm peach skin. |
| `lektsiya` лекция | 51 | A lecture hall with rising rows of small stylized clay listeners seen from behind and a speaker at a lectern with an empty screen. Warm beige and olive skin, dark brown and blond hair. |
| `diplom` диплом | 51 | A rolled white diploma tied with a blue ribbon and a round golden seal, lying beside a violet graduation cap. |
| `obshchezhitie` общежитие | 51 | A tall blue apartment block with many small windows, students' bicycles parked in front and laundry on one balcony. |
| `ekzamen` экзамен | 51 | A stylized clay student sitting alone at a small desk and writing a test with full concentration, a wall clock without numerals behind. Light olive skin and black hair. |
| `mikroskop` микроскоп | 51 | A single modern white and blue laboratory microscope with a small glass slide. |
| `kompyuter` компьютер | 51 | A small retro computer with a thick cream case, a plain glowing blue screen and a violet mouse. |
| `naushniki` наушники | 51 | A stylized clay teenager with closed eyes wearing large mint headphones and enjoying the music, two plain music notes in the air. Warm beige skin and light brown hair. |
| `klaviatura` клавиатура | 51 | A compact mechanical keyboard with blank rounded keys in white, blue and violet, seen from above at an angle. |
| `fotoapparat` фотоаппарат | 51 | A single compact photo camera with a large round lens, violet leather body and a mint strap, no brand. |
| `robot` робот | 51 | A small friendly white robot with a round head, two glowing blue eyes and violet joints waving one hand. |
| `batareyka` батарейка | 51 | Two upright cylindrical batteries, one blue and one mint, with shiny metal tips and a small yellow lightning shape between them. |
| `les` лес | 51 | An autumn forest clearing with tall straight trunks, orange and yellow crowns and fern leaves on the ground. |
| `reka` река | 52 | A wide calm blue river winding from distant soft green hills towards the viewer between two grassy banks with a few round trees and stones. |
| `beryoza` берёза | 51 | A single slender birch tree with white bark with dark marks and light green hanging leaves. |
| `grib` гриб | 51 | One large mushroom with a brown rounded cap and a thick white stem and two tiny ones beside it, on green moss. |
| `zvezda` звезда | 51 | A single large rounded five-pointed glowing golden star with a few tiny star dots around it. |
| `kostyor` костёр | 51 | A crackling campfire with warm orange flames on crossed logs inside a ring of grey stones. |
| `sobaka` собака | 51 | A single happy golden dog sitting with its tongue out, violet collar and a small mint ball next to its paw. |
| `medved` медведь | 51 | A single large friendly brown bear sitting upright on its hind legs. |
| `lisa` лиса | 51 | A single orange fox with a white chest and a big bushy tail standing sideways and looking at the viewer. |
| `yozh` ёж | 51 | A single small round hedgehog with brown spines, a pointed nose and one yellow leaf on its back. |
| `sova` сова | 51 | A single violet-grey owl with large round yellow eyes sitting on a branch. |
| `korova` корова | 51 | A single friendly white cow with black patches, a pink nose and a small golden bell. |
| `koshka` кошка | 51 | A playful grey kitten with stripes lying on its back and playing with a ball of violet yarn. |
| `chemodan` чемодан | 51 | A vintage brown leather suitcase with metal corners, two straps and a straw hat lying on top. |
| `bilet` билет | 52 | Two paper travel tickets with small notches on the sides, a dotted tear line and a simple blue train pictogram on each, no letters and no numbers, slightly overlapping. |
| `palatka` палатка | 51 | A single mint camping tent with an open entrance, a warm light inside and a small sleeping bag. |
| `muzey` музей | 51 | A museum hall with a white marble bust on a pedestal, two framed abstract pictures on the wall and a rope barrier. |
| `otdyhat` отдыхать | 51 | A stylized clay man lying in a hammock between two palm trees with a hat over his face. Warm brown skin and black hair. |
| `ryukzak` рюкзак | 51 | A large blue hiking rucksack with many pockets, a rolled violet sleeping mat on top and a metal water bottle at the side. |
| `poezd` поезд | 51 | A modern high-speed train with a long pointed white nose and a blue stripe coming out of a mint tunnel. |
| `metro` метро | 51 | An underground station platform with an arched ceiling, round lamps and a violet metro train with open doors. |
| `velosiped` велосипед | 51 | A small red children's bicycle with training wheels, a bell and colourful ribbons on the handlebar. |
| `korabl` корабль | 51 | A big white cruise ship with many round windows and a blue hull on calm water, front three-quarter view. |
| `samolyot` самолёт | 51 | A small red propeller airplane with two wings flying past a white cloud, side view. |
| `avtobus` автобус | 51 | A yellow city bus with large windows waiting at a bus stop with a small blue shelter and a bench. |
| `lodka` лодка | 51 | A single small wooden rowing boat with two oars floating on still water. |
| `programmist` программист | 51 | A stylized clay programmer in a violet hoodie seen from the side at a desk with two monitors showing simple coloured horizontal bars. Warm peach skin and dark brown hair. |
| `stroitel` строитель | 51 | A stylized clay builder in an orange helmet and a blue overall laying red bricks in a low wall with a trowel. Light olive skin and black hair. |
| `portfel` портфель | 51 | A single classic dark brown leather briefcase with a handle and two metal clasps. |
| `molotok` молоток | 51 | A single hammer with a blue rubber handle and a steel head and three nails beside it. |
| `sobesedovanie` собеседование | 51 | A stylized clay young applicant in a suit sitting opposite a smiling interviewer at a white desk with a blank sheet of paper. Warm beige and olive skin, dark brown and blond hair. |
| `pozharnyy` пожарный | 51 | A stylized clay firefighter in a dark blue uniform with a red helmet holding a water hose. Warm brown skin and black hair. |
| `vrach` врач | 51 | A stylized clay woman doctor in a white coat listening to the heartbeat of a small boy with a stethoscope. Warm peach skin, brown and black hair. |
| `gradusnik` градусник | 51 | A single glass medical thermometer with a red line inside and a round silver tip, simple tick marks, no numerals. |
| `spat` спать | 51 | A stylized clay toddler sleeping in a white cot and hugging a small brown teddy bear. Light olive skin and black hair. |
| `gulyat` гулять | 51 | A stylized clay elderly couple walking arm in arm along a park path with one round tree. Natural peach and brown skin, black and light brown hair. |
| `zub` зуб | 51 | A single large shiny white tooth with a small sparkle. |
| `aptechka` аптечка | 52 | An open white first-aid box with a plain mint green cross on the lid, inside rolled bandages, a small bottle, plasters and round-tipped scissors. |
| `schastlivyy` счастливый | 51 | A stylized clay young couple laughing with joy and holding hands, small hearts floating around them. Warm peach skin, brown and black hair. |
| `grustnyy` грустный | 51 | A stylized clay woman looking out with sad eyes, leaning her head on a window frame with raindrops on the glass. Warm peach skin and dark brown hair. |
| `serdityy` сердитый | 51 | Close-up of a stylized clay elderly man with bushy frowning eyebrows, an angry mouth and one raised finger. Light olive skin and black hair. |
| `skuchno` скучно | 51 | A stylized clay teenager lying bored over a desk with the cheek on one hand and half-closed eyes. Warm beige skin and light brown hair. |
| `plakat` плакать | 51 | A stylized clay little girl crying with big blue tears running down her cheeks, a broken toy in her hand. Warm brown skin and black hair. |
| `boyatsya` бояться | 51 | A stylized clay boy hiding under a blue blanket with only his big scared eyes visible, a long shadow on the wall. Warm peach skin and dark brown hair. |
| `dozhd` дождь | 51 | A stylized clay child in a yellow raincoat and rubber boots standing in the rain with open palms, blue raindrops falling. Warm peach skin, brown and black hair. |
| `sneg` снег | 51 | A small wooden cabin with a thick layer of white snow on the roof and two snow-covered fir trees. |
| `groza` гроза | 51 | A dark violet storm cloud with two bright yellow lightning bolts and heavy rain. |
| `tuman` туман | 51 | Three dark fir trees half hidden in thick horizontal layers of soft white fog. |
| `holodno` холодно | 51 | A stylized clay man in a thick blue winter coat shivering with crossed arms, a red nose and small ice crystals around him. Warm beige skin and light brown hair. |
| `zharko` жарко | 51 | A stylized clay woman in a summer top wiping sweat from her forehead next to a blue electric fan, a big sun behind her. Warm brown skin and black hair. |
| `shapka` шапка | 51 | A single knitted winter hat in violet with white stripes and a large fluffy pompom. |
| `varezhki` варежки | 51 | A pair of knitted red mittens with a white snowflake pattern connected by a string. |
| `sapogi` сапоги | 51 | A pair of tall brown winter boots with fluffy lining at the top. |
| `palto` пальто | 51 | A long camel-coloured wool coat with large buttons and a belt on a hanger. |
| `plate` платье | 51 | A short light summer dress with a wide skirt in mint with small white flowers on a hanger. |
| `ochki` очки | 51 | A single pair of round eyeglasses with a thin violet frame and clear lenses. |
| `magazin` магазин | 51 | A small corner shop with a large display window, a mint awning, a blue door and flower boxes, no sign. |
| `dengi` деньги | 51 | A neat stack of golden coins and a bundle of plain green banknotes without any print, tied with a band. |
| `podarok` подарок | 51 | A stylized clay girl joyfully opening a big blue gift box with light and confetti coming out of it. Warm peach skin and dark brown hair. |
| `pokupat` покупать | 51 | A stylized clay man handing a coin to a saleswoman behind a counter with fresh vegetables. Warm beige and olive skin, dark brown and blond hair. |
| `dorogoy` дорогой | 51 | A single sparkling large diamond on a dark violet velvet cushion under a clear glass dome. |
| `vesy` весы | 51 | Blue kitchen scales with a metal bowl full of oranges and a round dial without numerals. |
| `privet` Привет! | 51 | Two stylized clay schoolgirls waving happily to each other from a distance, backpacks on their shoulders. Natural peach and brown skin, black and light brown hair. |
| `spasibo` Спасибо! | 51 | A stylized clay young woman with a grateful smile, both hands pressed to her heart and a small bow of the head. Warm brown skin and black hair. |
| `s-dnyom-rozhdeniya` С днём рождения! | 52 | A stylized clay boy with brown hair and a blue paper party hat smiling behind a violet birthday cake with five burning candles, two friends beside him clapping, colourful balloons above. Warm peach skin. |
| `schastlivogo-puti` Счастливого пути! | 52 | A stylized clay couple standing on a station platform and waving goodbye, beside them a long blue passenger train with one open window where a smiling friend with blond hair leans out and waves back. Warm peach skin, brown and black hair. |
| `priyatnogo-appetita` Приятного аппетита! | 51 | A stylized clay waiter in a violet waistcoat placing a hot plate of food in front of a happy guest at a small table. Warm peach skin, brown and black hair. |
| `pismo` письмо | 52 | A sheet of paper with simple wavy handwriting lines half pulled out of an open violet envelope, a blue stamp with a plain flower in the corner, a fountain pen beside it. |
| `zvonit` звонить | 51 | A classic violet telephone with a round dial without numerals and a curly cord, ringing with small motion lines. |
| `budilnik` будильник | 52 | A round red alarm clock with two bells on top ringing, a white face with two dark clock hands and twelve small dash marks, no numerals. |
| `utro` утро | 52 | Sunrise: a big golden sun rising halfway behind soft green hills, long warm rays, a few small pink clouds, a blue bird singing on a branch in front. |
| `zima` зима | 51 | Two stylized clay children riding a wooden sledge down a snowy hill, white fir trees. Warm beige and olive skin, dark brown and blond hair. |
| `osen` осень | 51 | A pile of red, orange and yellow maple leaves with a small rake and a pair of rubber boots. |
| `odin` один | 51 | Exactly one single red cherry with a long stem in the middle of a large empty white plate. |
| `chetyre` четыре | 51 | Exactly four small yellow ducklings walking in a row from left to right. |
| `pozdno` поздно | 51 | A stylized clay man working at a desk late at night under a lamp, dark window with a moon, many empty coffee cups. Warm peach skin and dark brown hair. |

</details>

## Английские слова

<details>
<summary>Показать 127 сцен</summary>

| Картинка и слово | Номер | Сцена |
|---|:-:|---|
| `toothbrush` toothbrush | 51 | Two toothbrushes, one blue and one violet, standing in a white ceramic cup next to a tube of toothpaste without any print. |
| `shower` shower | 51 | A glass shower cabin with white tiles and a silver shower head with blue water drops streaming down. |
| `recycle` recycle | 51 | Three small sorting bins in blue, mint and yellow with lids; a plastic bottle, a newspaper roll and a glass jar drop into them. |
| `laundry` laundry | 51 | A white washing machine with a round glass door showing colourful clothes inside and a basket of folded clothes next to it. |
| `scissors` scissors | 51 | A single pair of open scissors with round violet handles and shiny steel blades, next to a paper strip cut in two. |
| `hurry` hurry | 51 | A stylized clay businessman running late with a flying tie, a slice of toast in one hand and an open briefcase with papers falling out. Warm peach skin and dark brown hair. |
| `apple` apple | 52 | One shiny whole red apple with a brown stem, standing on a small blue saucer, in front of it one thin apple slice with two dark seeds. |
| `sandwich` sandwich | 51 | A triangular toasted sandwich with layers of lettuce, tomato, cheese and ham held by a small wooden stick. |
| `breakfast` breakfast | 51 | A plate with a fried egg, two sausages, beans and a slice of toast, a small pot of jam beside it, top view at an angle. |
| `orange-juice` orange juice | 51 | A tall glass of bright orange juice with a straw and half a juicy orange beside it. |
| `strawberry` strawberry | 51 | Three shiny red strawberries with green leaves in a small white bowl. |
| `coffee` coffee | 51 | A takeaway paper coffee cup with a blue lid and a violet sleeve, a few coffee beans scattered around. |
| `cut` cut | 51 | Two stylized clay hands cutting an orange carrot into round slices with a kitchen knife on a wooden board. Warm peach skin. |
| `delicious` delicious | 51 | A stylized clay girl with closed eyes licking her lips with delight, a fork in her hand and a slice of chocolate cake in front of her. Warm beige skin and light brown hair. |
| `house` house | 51 | A cosy red brick terraced house with white windows, a blue door, a chimney and a small front hedge. |
| `sofa` sofa | 51 | A single long blue three-seat sofa with two violet cushions and short wooden legs. |
| `bookshelf` bookshelf | 51 | A small white wall shelf with a row of colourful books, a tiny cactus and a round clock without numerals. |
| `stairs` stairs | 51 | A wooden staircase with a white banister leading upwards, violet carpet runner on the steps. |
| `garden` garden | 51 | A small back garden with flower beds, a watering can, a small green lawn, a wooden table and a round hedge. |
| `fireplace` fireplace | 51 | A white brick fireplace with a warm burning fire inside and two candles on the mantelpiece. |
| `parents` parents | 51 | A stylized clay mother and father swinging their small child by the hands between them while walking. Warm peach skin, brown and black hair. |
| `daughter` daughter | 52 | A stylized clay father with dark hair crouching and tying the shoelaces of his little daughter with two blond pigtails and a violet dress, she holds a small teddy bear. Warm peach skin. |
| `wedding` wedding | 51 | A tall three-tier white wedding cake with sugar flowers and tiny bride and groom figures on top. |
| `pet` pet | 51 | A stylized clay boy brushing a fluffy guinea pig on his lap, with a small cage and a food bowl beside him. Light olive skin and black hair. |
| `family-tree` family tree | 51 | A stylized tree whose branches carry seven small round portrait frames with simple stylized clay faces of people of different ages. |
| `play` play | 51 | Two stylized clay children building a tall tower of colourful wooden blocks on the floor. Warm peach skin, brown and black hair. |
| `friend` friend | 51 | Two stylized clay teenage girls taking a selfie together with a small phone and laughing. Warm beige and olive skin, dark brown and blond hair. |
| `police-officer` police officer | 51 | A stylized clay police officer in a dark blue uniform and cap with a plain silver badge raising one hand to stop traffic. Warm peach skin and dark brown hair. |
| `astronaut` astronaut | 51 | A stylized clay astronaut in a white space suit with a violet visor floating next to a small grey moon, no flags or logos. Light olive skin and black hair. |
| `tall` tall | 51 | A very tall stylized clay basketball player standing next to a very short friend who looks up at him. Warm beige and olive skin, dark brown and blond hair. |
| `dance` dance | 51 | A stylized clay ballet dancer in a violet tutu balancing on one foot with arms raised. Warm brown skin and black hair. |
| `team` team | 51 | Five stylized clay players in matching blue sports shirts without numbers standing in a huddle with arms on shoulders, a ball in front. Warm peach skin, brown and black hair. |
| `book` book | 51 | An open storybook with a small paper castle, trees and clouds popping up from its pages. |
| `backpack` backpack | 51 | An open yellow school backpack with books, a ruler and a water bottle sticking out of the top. |
| `globe` globe | 51 | A single school globe on a golden stand with plain green continents and blue oceans, no labels. |
| `teacher` teacher | 51 | A stylized clay woman teacher with glasses pointing with a wooden stick to simple shapes on a whiteboard. Light olive skin and black hair. |
| `draw` draw | 51 | A stylized clay child lying on the floor and drawing a colourful rainbow and a sun with crayons on a big sheet of paper. Natural peach and brown skin, black and light brown hair. |
| `calculator` calculator | 51 | A single pocket calculator with round blank coloured keys and an empty grey display. |
| `student` student | 51 | Three stylized clay students walking together and chatting, with books and shoulder bags in blue, violet and mint. Warm peach skin, brown and black hair. |
| `campus` campus | 51 | An isometric miniature campus map model with several white buildings, green lawns, trees, paths and a sports field seen from above. |
| `presentation` presentation | 51 | A stylized clay young man presenting next to a large screen with a simple bar chart and a pie chart without text. Warm peach skin and dark brown hair. |
| `chemistry` chemistry | 51 | Three glass laboratory flasks of different shapes with blue, violet and mint liquids, bubbles rising from one of them. |
| `research` research | 51 | A large magnifying glass over a pile of papers with simple charts and grey lines, with a sticky note and a pen. |
| `study` study | 51 | A stylized clay young woman making notes late in the evening at a desk with stacks of books, a lamp and a mug. Light olive skin and black hair. |
| `laptop` laptop | 51 | A slim silver laptop half open at an angle with a glowing blue and violet wave on its screen. |
| `smartphone` smartphone | 51 | A smartphone leaning against a small stack of books, its screen shows a simple grid of rounded coloured squares without symbols. |
| `video-game` video game | 51 | A white and violet game controller with blank buttons and two small sticks, colourful pixel-like cubes floating above it. |
| `smartwatch` smartwatch | 51 | A square smartwatch with a mint rubber strap and a dark screen showing three simple coloured rings. |
| `drone` drone | 51 | A small white flying drone with four propellers and a round camera below it hovering in the air. |
| `solar-panel` solar panel | 51 | Two tilted dark blue solar panels with a grid of cells on metal stands in green grass under a small sun. |
| `tree` tree | 51 | A very old wide oak tree with a thick twisted trunk, a wooden swing hanging from one branch. |
| `waterfall` waterfall | 51 | A waterfall streaming from a high grey rock covered with moss into a round turquoise pool with white mist. |
| `island` island | 52 | A small round sandy island with two leafy green palm trees and one grey rock in the middle of blue water with gentle waves. |
| `desert` desert | 51 | Smooth golden sand dunes with sharp shadows and one tall green cactus. |
| `sunflower` sunflower | 51 | A single large sunflower with bright yellow petals, a dark brown centre and a thick green stem with two leaves. |
| `volcano` volcano | 51 | A dark cone-shaped volcano with glowing orange lava flowing down its sides and a puff of smoke. |
| `beach` beach | 51 | A sandy beach with a blue and white striped parasol, a sunbed, a bucket with a spade and a beach ball. |
| `rabbit` rabbit | 52 | A single small white rabbit with exactly two long upright ears and a round fluffy tail sitting in profile on green grass, one orange carrot lying in front of it. |
| `elephant` elephant | 51 | A single friendly grey-blue elephant with big ears and a raised trunk, side view. |
| `penguin` penguin | 51 | A single black and white penguin with an orange beak standing on a small floating piece of ice. |
| `duck` duck | 51 | A single mallard duck with a green head swimming on blue water with soft circles around it. |
| `frog` frog | 51 | A single bright green frog with big eyes sitting on a round lily pad with a pink water lily. |
| `squirrel` squirrel | 51 | A single red squirrel with a big curled fluffy tail holding a brown acorn in its paws. |
| `giraffe` giraffe | 51 | A single giraffe with brown patches and a very long neck reaching for the leaves of a tall tree. |
| `airport` airport | 51 | A small airport with a control tower, a glass terminal building and one parked white airplane without markings. |
| `compass` compass | 51 | A single golden round compass with an open lid and a red and blue needle, plain dial without letters. |
| `hike` hike | 51 | A stylized clay hiker with a blue backpack and two walking poles standing on a rocky hill top and looking into the distance. Warm beige skin and light brown hair. |
| `souvenir` souvenir | 51 | A snow globe with a tiny castle inside, a small painted wooden doll and a blank postcard. |
| `lighthouse` lighthouse | 51 | A tall red and white striped lighthouse on a small rock in the sea with a soft yellow beam of light. |
| `tourist` tourist | 52 | A stylized clay tourist with a sun hat, sunglasses and a colourful shirt, a camera hanging around the neck, holding a large unfolded paper map with both hands, a small blue suitcase beside. Warm peach skin and brown hair. |
| `car` car | 51 | A small red convertible car with an open roof driving on a curved road, side view. |
| `bus` bus | 51 | A red double-decker bus with two rows of windows, three-quarter front view, no text. |
| `bicycle` bicycle | 51 | A vintage black and cream bicycle with a brown leather saddle leaning on a lamp post, with a basket of flowers. |
| `motorcycle` motorcycle | 51 | A single blue motorcycle with two black tyres and a round headlight, side view. |
| `helicopter` helicopter | 51 | A single rounded orange helicopter with a glass cabin and turning rotor blades in the air. |
| `sailing-boat` sailing boat | 51 | A small sailing boat with two big white triangular sails and a violet stripe leaning on blue waves. |
| `fast` fast | 51 | A spotted yellow cheetah running at full speed with stretched legs and a small cloud of dust behind. |
| `farmer` farmer | 51 | A stylized clay farmer in a straw hat and blue dungarees holding a wooden crate of vegetables in front of a small red barn. Warm peach skin and dark brown hair. |
| `hairdresser` hairdresser | 52 | A stylized clay hairdresser in a mint apron standing behind a seated client and cutting her long brown hair with scissors and a comb, the client wears a violet cape and sits in a salon chair. Warm peach skin, the hairdresser has short black hair. |
| `mechanic` mechanic | 52 | A stylized clay mechanic in a blue overall and cap standing in front of a small violet car with an open bonnet, holding a big steel wrench in one hand and a cloth in the other. Warm peach skin and brown hair. |
| `desk` desk | 51 | A single empty wooden office desk with three drawers and a blue swivel chair. |
| `photographer` photographer | 51 | A stylized clay photographer bending behind a camera on a tripod next to a large white studio umbrella light. Warm brown skin and black hair. |
| `work-from-home` work from home | 51 | A stylized clay woman in slippers working on a laptop on a sofa with a cat sleeping next to her and a cup of tea. Warm peach skin and dark brown hair. |
| `nurse` nurse | 51 | A stylized clay nurse in a mint uniform with a small cap holding a tray with a glass of water and pills. Light olive skin and black hair. |
| `bandage` bandage | 51 | A stylized clay arm with a neatly wrapped white bandage, and a partly unrolled roll of bandage beside it. Warm peach skin. |
| `exercise` exercise | 51 | A stylized clay man lifting two violet dumbbells in a small gym, concentrated face, mint sports shirt. Warm brown skin and black hair. |
| `healthy` healthy | 51 | A large white bowl of fresh colourful salad with avocado, tomatoes, cucumber and leaves. |
| `catch-a-cold` catch a cold | 51 | A stylized clay man wrapped in a blanket sneezing into a white tissue, red nose, a steaming mug beside him. Warm peach skin and dark brown hair. |
| `relax` relax | 52 | A stylized clay woman in long comfortable violet home clothes leaning back in a big soft blue beanbag chair with closed eyes and a small smile, hands folded on her lap, a cup of tea and a candle on a tiny table beside. Warm peach skin and dark brown hair. |
| `happy` happy | 51 | Close-up of a stylized clay young woman with red hair beaming with a wide happy smile and rosy cheeks. Warm peach skin. |
| `excited` excited | 51 | A stylized clay boy with sparkling eyes and clenched raised fists jumping in front of a packed suitcase. Warm brown skin and black hair. |
| `surprised` surprised | 51 | A stylized clay woman with both hands on her cheeks and an open round mouth looking at an opened gift box with a spring toy popping out. Warm peach skin and dark brown hair. |
| `proud` proud | 51 | A stylized clay girl standing straight with her chin up, holding a golden trophy cup high with one hand. Light olive skin and black hair. |
| `worried` worried | 51 | A stylized clay man biting his nails and looking at a small phone, worried eyebrows, a tangled scribble cloud above his head. Warm beige skin and light brown hair. |
| `calm` calm | 51 | A stylized clay woman meditating cross-legged with closed eyes next to a stack of three balanced smooth stones. Warm brown skin and black hair. |
| `sunny` sunny | 51 | A bright sun wearing no face above a green park meadow with a picnic blanket and long soft shadows. |
| `windy` windy | 52 | A stylized clay woman walking against a strong wind, her umbrella turned inside out, her long brown hair and violet scarf blown far to one side, a bent tree and many flying leaves. Warm peach skin. |
| `cloudy` cloudy | 51 | Several grey and white clouds of different sizes completely covering a pale sun above small city rooftops. |
| `snowflake` snowflake | 51 | A single large detailed symmetrical ice-blue snowflake crystal with six branches. |
| `tornado` tornado | 51 | A tall grey twisting tornado funnel over a flat field with small pieces of wood flying around it. |
| `puddle` puddle | 51 | Two yellow rubber boots of a child splashing into a blue puddle of water, drops flying around. |
| `t-shirt` T-shirt | 51 | A single plain mint short-sleeved T-shirt laid flat. |
| `jeans` jeans | 51 | A single folded pair of dark blue denim jeans with a brown belt. |
| `sunglasses` sunglasses | 51 | A single pair of stylish sunglasses with dark lenses and an orange frame lying on sand. |
| `jacket` jacket | 51 | A single dark green bomber jacket with a zipper hanging on a hook. |
| `hat` hat | 51 | A single elegant wide-brimmed straw hat with a violet ribbon. |
| `ring` ring | 51 | A single golden ring with a blue gemstone standing in a small open violet jewellery box. |
| `supermarket` supermarket | 51 | A supermarket aisle with shelves full of colourful plain boxes, bottles and fruit on both sides. |
| `pay` pay | 51 | A stylized clay hand holding a blank blue bank card above a small payment terminal with a green light. Warm peach skin. |
| `coin` coin | 51 | One large shiny golden coin with a simple embossed star standing upright on its edge. |
| `queue` queue | 51 | Six stylized clay people standing one behind another in a line, seen from the side, the last one checks his watch. Natural peach and brown skin, black and light brown hair. |
| `try-on` try on | 51 | A stylized clay woman holding a violet dress in front of her and looking at herself in a tall mirror in a clothes shop. Warm brown skin and black hair. |
| `bakery` bakery | 51 | A bakery counter with glass display full of croissants, buns and baguettes, a blue striped awning above. |
| `good-luck` Good luck! | 51 | A bright green four-leaf clover next to a golden horseshoe with a small violet ribbon. |
| `congratulations` Congratulations! | 53 | A smiling stylized clay young man with brown hair in a violet shirt giving a big bouquet of flowers to a happy woman with black hair in a blue dress, colourful confetti falling above them. Warm peach skin. |
| `good-night` Good night! | 51 | A stylized clay mother tucking her child into bed under a starry violet night lamp. Natural peach and brown skin, black and light brown hair. |
| `how-can-i-help` How can I help you? | 51 | A friendly stylized clay support agent with a headset and a microphone behind a small help desk, smiling. Warm beige skin and light brown hair. |
| `listen` listen | 51 | A stylized clay man cupping one hand behind his ear and leaning forward to listen carefully, small sound waves in the air. Warm brown skin and black hair. |
| `newspaper` newspaper | 51 | A folded newspaper with plain grey lines instead of text and one empty picture box, a cup of tea beside it. |
| `whisper` whisper | 51 | A stylized clay girl whispering a secret into the ear of another girl behind her raised hand. Natural peach and brown skin, black and light brown hair. |
| `clock` clock | 51 | A tall wooden grandfather clock with a golden pendulum and a plain white face without numerals. |
| `birthday` birthday | 51 | A small round birthday cake with three burning candles, two balloons and a party hat beside it. |
| `spring` spring | 51 | A blossoming pink cherry branch with a small blue bird and a nest with three eggs. |
| `summer` summer | 51 | An ice cream cone with two scoops, violet and mint, next to flip-flops and an inflatable ring. |
| `sunset` sunset | 51 | A big orange sun half sunk into a calm sea with a glowing reflection and pink and violet clouds. |
| `two` two | 51 | Exactly two matching tea cups side by side, one blue and one violet, nothing else. |
| `first` first | 51 | A stylized clay runner breaking through a finish ribbon with raised arms, two other runners behind her. Warm peach skin, brown and black hair. |

</details>
