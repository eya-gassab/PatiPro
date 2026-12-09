# PâtiPro — Gestion d'une pâtisserie à domicile

Application Android qui aide une **pâtissière à domicile** (qui vend via Instagram / Facebook)
à **calculer le vrai prix de revient de ses gâteaux** et à **suivre ses commandes et acomptes**,
pour ne plus vendre à perte.

- **Pour qui ?** Une micro-entreprise de pâtisserie à domicile en Tunisie.
- **Quel problème ?**
  - Des prix fixés « au feeling ».
  - Des ventes à perte sans le savoir.
  - Des commandes et acomptes éparpillés dans les messages.
- **Contraintes :**
  - 100 % hors ligne : aucune connexion internet, aucun compte, aucune permission.
  - Données stockées sur le téléphone.
  - Montants en **dinars tunisiens** avec 3 décimales (`12,500 DT`).

## Fonctionnalités

| Écran | Ce qu'on peut faire |
|---|---|
| **Accueil** (1er lancement) | Présentation de l'app en 3 points, bouton « Commencer ». |
| **Tableau de bord** | Commandes en retard et ventes à perte (cartes rouges s'il y en a), reste à encaisser, chiffre d'affaires et bénéfice estimé du mois, recette la plus rentable, livraisons des 7 prochains jours, bouton « Nouvelle commande ». |
| **Commandes** | Liste triée par date de livraison. Chaque carte affiche un statut coloré (À préparer, Prête, Livrée), le badge « Vente à perte » et le reste à payer. Filtres : Toutes, À préparer, Prêtes, Livrées, Non soldées. Actions rapides : marquer prête, marquer livrée, encaisser le reste, toutes annulables. |
| **Formulaire commande** | Cliente, téléphone, gâteau, quantité, date (calendrier), prix pré-rempli avec le prix conseillé × quantité, acompte, statut. Coût, bénéfice et reste à payer s'affichent en direct. Une confirmation est demandée avant d'enregistrer une vente à perte. |
| **Recettes** | Cartes : prix de revient, prix conseillé, coût par part. |
| **Détail recette** | Décomposition du coût ingrédient par ingrédient (quantité, coût, % du total), frais annexes, prix conseillé ; modifier / supprimer. |
| **Formulaire recette** | Nom, parts, frais annexes, marge (curseur 0–150 %), notes. La liste d'ingrédients se modifie librement (ajouter, retirer). Le prix de revient et le prix conseillé se calculent en direct. |
| **Ingrédients** | Prix du paquet et coût unitaire (ex. `0,012 DT / g`). Formulaire : nom, unité (g, ml, pièce), quantité et prix du paquet. |

**Fiabilité :**
- **Saisie et suppressions :**
  - Les erreurs de saisie s'affichent sous le champ concerné.
  - Toute suppression demande une confirmation.
  - Supprimer un ingrédient utilisé dans une recette, ou une recette liée à des commandes, est **refusé** avec un message clair.
- **Écrans :**
  - Chaque liste vide affiche un état vide avec une action.
  - La saisie est conservée à la rotation de l'écran.
- **Données de démonstration :** 10 ingrédients, 3 recettes et 4 commandes sont chargés au premier lancement. Une des commandes est volontairement vendue à perte.

## Formules (`domain/CostCalculator`)

| Calcul | Formule |
|---|---|
| Coût ingrédients | Σ (quantité × prix du paquet / quantité du paquet) |
| Prix de revient | coût ingrédients + frais annexes |
| Coût par part | prix de revient / nombre de parts |
| Prix de vente conseillé | prix de revient × (1 + marge / 100), **arrondi au 0,500 DT supérieur** |
| Reste à payer | prix de vente − acompte |
| Bénéfice d'une commande | prix de vente − prix de revient × quantité |
| Vente à perte | bénéfice < 0 |
| Recette la plus rentable | meilleure marge réelle moyenne : (prix − coût) / coût × 100 |

- Les coûts ne sont **jamais stockés** : ils sont recalculés à la volée. Si le prix d'un ingrédient change, tous les prix de revient, bénéfices et statistiques se mettent à jour automatiquement.
- Les divisions par zéro (0 part, paquet de 0, liste vide) donnent 0.

## Architecture

- Java 11, mises en page XML et Material 3.
- `minSdk 26` (Android 8.0), `targetSdk 37`.
- Architecture **MVVM** : `Entity → DAO → Repository → ViewModel (LiveData) → Activity / Fragment`.

```
com.eyagassab.patipro
├── data/entity/      Ingredient, Recipe, RecipeIngredient, CustomerOrder, OrderStatus
├── data/dao/         IngredientDao, RecipeDao, RecipeIngredientDao, OrderDao
├── data/db/          AppDatabase (Room), Converters, DemoDataSeeder (données de démo)
├── data/model/       RecipeWithCost, OrderWithCost, RecipeIngredientDetail (coûts calculés)
├── data/repository/  PatisserieRepository (écritures en arrière-plan via ExecutorService)
├── domain/           CostCalculator, DashboardStats (Java pur, testés en JUnit)
├── ui/dashboard/     Tableau de bord
├── ui/orders/        Liste, formulaire et sélecteur de date des commandes
├── ui/recipes/       Liste, détail et formulaire des recettes
├── ui/ingredients/   Liste et formulaire des ingrédients
├── ui/onboarding/    Écran d'accueil du premier lancement
├── ui/common/        Composants partagés (formulaires, états vides, statuts, bord à bord)
├── util/             MoneyFormat (DT), DateFormat, QuantityFormat
└── MainActivity      BottomNavigationView + 4 fragments
```

- **Room (SQLite)** stocke les données.
  - La recette supprime ses lignes d'ingrédients en cascade (`ON DELETE CASCADE`).
  - Un ingrédient utilisé ou une recette commandée ne peut pas être supprimé (`ON DELETE RESTRICT`).
- **Threads** :
  - Aucun accès à la base sur le thread principal.
  - Les lectures sont des `LiveData` Room ; les écritures passent par un `ExecutorService`.
- **Mise à jour des écrans** : des `MediatorLiveData` combinent commandes, recettes et ingrédients, et chaque écran se rafraîchit seul après chaque modification.
- **Format des montants** : centralisé dans `MoneyFormat`. Toutes les chaînes de l'interface sont dans `res/values/strings.xml`.

## Tests

```bash
gradlew.bat testDebugUnitTest            # tests unitaires JUnit
gradlew.bat connectedDebugAndroidTest    # test instrumenté (émulateur requis)
```

**Tests unitaires :**
- `CostCalculatorTest` : coûts, prix conseillé et arrondi, reste à payer, bénéfice, vente à perte, divisions par zéro.
- `DashboardStatsTest` : statistiques du tableau de bord.
- `MoneyFormatTest`, `QuantityFormatTest`, `RecipeWithCostTest`.

**Test instrumenté :** `RecipeCostUpdateTest` vérifie que changer le prix d'un ingrédient met à jour le prix de revient de la recette.

## Installation

### Installer l'APK fourni
1. Copier `app-debug.apk` sur le téléphone ou l'émulateur (Android 8.0 ou plus).
   - Sur un émulateur, glisser-déposer le fichier sur sa fenêtre suffit.
   - Avec adb : `adb install app-debug.apk`.
2. Sur un téléphone, autoriser l'installation depuis des sources inconnues si Android le demande.
3. Lancer **PâtiPro**. L'écran d'accueil s'affiche, puis le tableau de bord avec les données de démonstration.

### Compiler depuis les sources
1. Ouvrir le dossier dans Android Studio (JDK 17 ou plus).
2. Lancer `gradlew.bat assembleDebug` (Windows) ou `./gradlew assembleDebug` (macOS / Linux).
3. L'APK est généré dans `app/build/outputs/apk/debug/app-debug.apk`.

Pour revoir l'écran d'accueil et retrouver les données de démonstration, désinstaller puis
réinstaller l'application, ou effacer ses données dans les paramètres Android.
