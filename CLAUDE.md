# PâtiPro — Gestion d'une pâtisserie à domicile

> Fichier de contexte pour Claude Code. Lis-le entièrement avant chaque tâche et respecte-le strictement.

## 1. Le projet en une phrase
Application Android qui aide une **pâtissière à domicile** (qui vend via Instagram/Facebook) à **calculer le vrai prix de revient de ses gâteaux** et à **suivre ses commandes et acomptes**, pour ne plus vendre à perte.

- **Utilisateur cible** : pâtissière / micro-entreprise de pâtisserie à domicile (Tunisie).
- **Problème** : prix fixés « au feeling », ventes à perte sans le savoir, commandes et acomptes éparpillés dans les messages.
- **Contexte de correction** : le professeur installe l'APK et teste **seul**, sans explication orale. L'app doit être compréhensible en 30 secondes, ne jamais planter et fonctionner **100 % hors ligne**.

## 2. Contraintes techniques (non négociables)
- Langage : **Java** uniquement (pas de Kotlin dans le code source de l'app).
- UI : **XML layouts** + **Material Components** (Material 3). Pas de Jetpack Compose.
- `minSdk 26` (Android 8.0), `targetSdk` / `compileSdk` = version proposée par Android Studio (34 ou 35).
- Persistance : **Room** (SQLite) avec `annotationProcessor "androidx.room:room-compiler"` (Java → annotationProcessor, PAS kapt/ksp).
- Architecture : **MVVM** — Entity → DAO → Repository → ViewModel (LiveData) → Activity/Fragment.
- Accès base de données **jamais sur le thread principal** (ExecutorService dans le Repository).
- **Aucun backend, aucune connexion internet, aucune permission dangereuse.**
- Éviter les bibliothèques externes non indispensables (pas de JitPack). Les « graphiques » se font avec des `LinearProgressIndicator` / barres XML simples.
- Devise : **DT** (dinar tunisien), affichage avec 3 décimales : `12,500 DT`. Centraliser le formatage dans une classe utilitaire.
- Langue de l'interface : **français**. Toutes les chaînes dans `strings.xml`.
- Le projet doit **compiler sans erreur** : vérifier avec `./gradlew assembleDebug` (ou `gradlew.bat assembleDebug` sous Windows) après chaque étape.

## 3. Structure des packages
```
<package racine>/
  data/entity/      Ingredient, Recipe, RecipeIngredient, CustomerOrder, OrderStatus
  data/dao/         IngredientDao, RecipeDao, RecipeIngredientDao, OrderDao
  data/db/          AppDatabase (+ Callback de données de démo), Converters
  data/repository/  PatisserieRepository
  domain/           CostCalculator (calculs purs, sans Android → testable en JUnit)
  ui/dashboard/     DashboardFragment, DashboardViewModel
  ui/orders/        OrdersFragment, OrderAdapter, OrderFormActivity, OrdersViewModel
  ui/recipes/       RecipesFragment, RecipeAdapter, RecipeDetailActivity, RecipeFormActivity, RecipesViewModel
  ui/ingredients/   IngredientsFragment, IngredientAdapter, IngredientFormActivity, IngredientsViewModel
  ui/onboarding/    OnboardingActivity
  util/             MoneyFormat, DateFormat
  MainActivity      (BottomNavigationView + 4 fragments)
```

## 4. Modèle de données (Room)

### Ingredient
| Champ | Type | Note |
|---|---|---|
| id | long PK auto | |
| name | String | obligatoire, unique (insensible à la casse) |
| unit | String | `g`, `ml` ou `pièce` |
| packQuantity | double | quantité du paquet acheté, dans `unit` (ex. 1000 g) — > 0 |
| packPrice | double | prix du paquet en DT — > 0 |

`costPerUnit = packPrice / packQuantity`

### Recipe
| Champ | Type | Note |
|---|---|---|
| id | long PK auto | |
| name | String | obligatoire |
| portions | int | nombre de parts ≥ 1 |
| extraCosts | double | emballage, boîte, gaz/électricité (DT) ≥ 0 |
| marginPercent | double | marge souhaitée, défaut 40 |
| notes | String | optionnel |

### RecipeIngredient (table de liaison)
| Champ | Type | Note |
|---|---|---|
| id | long PK auto | |
| recipeId | long FK → Recipe | `ON DELETE CASCADE` |
| ingredientId | long FK → Ingredient | `ON DELETE RESTRICT` |
| quantity | double | dans l'unité de l'ingrédient, > 0 |

### CustomerOrder (ne pas nommer `Order` : mot réservé SQL)
| Champ | Type | Note |
|---|---|---|
| id | long PK auto | |
| clientName | String | obligatoire |
| clientPhone | String | optionnel |
| recipeId | long FK → Recipe | `ON DELETE RESTRICT` |
| quantity | int | nombre de gâteaux ≥ 1 |
| deliveryDate | long | timestamp (début de journée) |
| salePrice | double | prix total convenu (pré-rempli avec le prix conseillé × quantité, modifiable) |
| amountPaid | double | acompte / montant déjà encaissé, 0 ≤ amountPaid ≤ salePrice |
| status | String | `A_PREPARER`, `PRET`, `LIVRE` |
| createdAt | long | timestamp |

## 5. Règles métier et formules (dans `CostCalculator`)
1. **Coût ingrédients d'une recette** = Σ ( quantity × ingredient.packPrice / ingredient.packQuantity )
2. **Prix de revient** = coût ingrédients + extraCosts
3. **Coût par part** = prix de revient / portions
4. **Prix de vente conseillé** = prix de revient × (1 + marginPercent / 100), **arrondi au 0,500 DT supérieur**
5. **Reste à payer** d'une commande = salePrice − amountPaid
6. **Bénéfice d'une commande** = salePrice − (prix de revient × quantity)
7. **Vente à perte** : si bénéfice < 0 → badge rouge « Vente à perte » sur la commande + avertissement dans le formulaire avant d'enregistrer (l'utilisatrice peut confirmer quand même).
8. Les coûts des recettes sont **calculés à la volée** (jamais stockés) : si le prix d'un ingrédient change, tous les prix de revient se mettent à jour automatiquement.
9. Diviser par zéro est impossible : gérer portions = 0, packQuantity = 0, liste vide → 0.

### Tableau de bord
- **À livrer dans les 7 prochains jours** (statut ≠ LIVRE) : liste triée par date, max 5.
- **Commandes en retard** : deliveryDate < aujourd'hui et statut ≠ LIVRE (carte rouge si > 0).
- **Reste à encaisser** = Σ (salePrice − amountPaid) de toutes les commandes.
- **Chiffre d'affaires du mois** = Σ salePrice des commandes dont deliveryDate est dans le mois courant.
- **Bénéfice estimé du mois** = Σ bénéfice des commandes du mois courant.
- **Ventes à perte** : nombre de commandes avec bénéfice < 0 (alerte si > 0).
- **Recette la plus rentable** : meilleure marge réelle moyenne.

## 6. Écrans
1. **Onboarding** (premier lancement uniquement, SharedPreferences) : 1 écran — titre « Calculez le vrai prix de vos gâteaux », 3 points clés, bouton « Commencer ».
2. **MainActivity** : BottomNavigationView — Tableau de bord · Commandes · Recettes · Ingrédients.
3. **Tableau de bord** : cartes de statistiques (section 5), liste des prochaines livraisons, FAB « Nouvelle commande ».
4. **Commandes** : liste (cliente, gâteau, date, prix, reste à payer, chip de statut coloré, badge vente à perte) ; filtres par chips : Toutes / À préparer / Prêtes / Livrées / Non soldées ; tri par date de livraison ; FAB ajout ; clic → édition ; actions rapides : « Marquer prête », « Marquer livrée », « Encaisser le reste ».
5. **Formulaire commande** : cliente, téléphone, recette (Spinner/ExposedDropdown), quantité, date (DatePickerDialog), prix (pré-rempli, modifiable), acompte, statut ; affichage en direct du prix de revient total, du bénéfice et du reste à payer.
6. **Recettes** : liste en cartes (nom, parts, prix de revient, prix conseillé, coût par part) ; FAB ajout.
7. **Détail recette** : tableau de décomposition des coûts (chaque ingrédient : quantité, coût, % du total), frais annexes, prix de revient, coût par part, prix conseillé ; boutons Modifier / Supprimer.
8. **Formulaire recette** : nom, parts, frais annexes, marge (Slider 0–150 %), notes, + liste dynamique d'ingrédients (ajouter / retirer une ligne : ingrédient + quantité avec l'unité affichée) ; calcul en direct du prix de revient et du prix conseillé.
9. **Ingrédients** : liste (nom, prix du paquet, coût unitaire ex. « 0,012 DT / g ») ; FAB ajout ; formulaire nom / unité / quantité du paquet / prix.

## 7. Validation et robustesse
- Champs obligatoires vides → erreur sur le `TextInputLayout` (pas de Toast seul).
- Nombres négatifs ou nuls refusés là où c'est illogique ; acompte > prix refusé.
- Suppression → `MaterialAlertDialog` de confirmation.
- Supprimer un ingrédient utilisé dans une recette → refusé avec message clair (« Utilisé dans 2 recettes »).
- Supprimer une recette liée à des commandes → refusé avec message clair.
- **États vides** sur chaque liste : icône + texte + action (« Aucune recette. Ajoutez votre premier gâteau »).
- Rotation d'écran sans perte de données ni crash.

## 8. Données de démonstration (au premier lancement, via `RoomDatabase.Callback#onCreate`)
Prix indicatifs en DT.
- **Ingrédients** : Farine (1000 g, 1,200) · Sucre (1000 g, 1,800) · Beurre (200 g, 4,500) · Œufs (30 pièces, 13,500) · Chocolat noir (200 g, 6,500) · Crème fraîche (200 ml, 3,200) · Lait (1000 ml, 1,350) · Amandes (500 g, 17,000) · Levure chimique (10 g, 0,300) · Fromage frais (250 g, 6,000).
- **Recettes** :
  - Gâteau au chocolat (8 parts, frais 2,000, marge 40 %) : farine 200 g, sucre 150 g, beurre 150 g, œufs 4, chocolat 200 g, levure 10 g.
  - Tarte aux amandes (10 parts, frais 2,500, marge 50 %) : farine 250 g, beurre 125 g, sucre 150 g, amandes 200 g, œufs 3.
  - Cheesecake (8 parts, frais 3,000, marge 45 %) : fromage frais 500 g, sucre 120 g, œufs 3, crème fraîche 200 ml, beurre 80 g, farine 150 g.
- **Commandes** (dates relatives à aujourd'hui) : 
  - Amira — Gâteau au chocolat ×1, dans 2 jours, prix conseillé, acompte 10 DT, À préparer.
  - Sana — Cheesecake ×2, dans 5 jours, prix conseillé, acompte 0, À préparer.
  - Yasmine — Tarte aux amandes ×1, hier, prix conseillé, payé en totalité, Livrée.
  - Nour — Gâteau au chocolat ×1, dans 1 jour, **prix volontairement inférieur au prix de revient** (pour montrer l'alerte vente à perte), acompte 5 DT, Prête.

## 9. Design
- Material 3, thème clair, couleur primaire **rose framboise** (#C2185B), secondaire **chocolat** (#6D4C41), fond crème (#FFF8F5).
- Cartes `MaterialCardView` arrondies (16dp), espacements multiples de 8dp, typographie Material.
- Icône de lancement personnalisée (vector drawable simple : gâteau) et nom d'app **PâtiPro**.
- Chips de statut : À préparer = orange, Prête = bleu, Livrée = vert ; Vente à perte = rouge.
- Icônes Material vector drawables (pas d'images téléchargées).

## 10. Qualité
- Tests JUnit pour `CostCalculator` (coût, prix conseillé + arrondi, reste à payer, bénéfice, vente à perte, divisions par zéro).
- Code commenté brièvement (Javadoc sur les classes principales), noms clairs, pas de code mort.
- `README.md` : description, fonctionnalités, architecture, formules, installation de l'APK.
