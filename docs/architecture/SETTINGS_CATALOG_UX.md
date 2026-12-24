# Cadre commun des saisies et des réglages

Toute saisie du journal et tout éditeur des Réglages partagent le même cadre.
Un nouvel écran réutilise ces composants (`core/designsystem/component/`).

| Besoin | Composant |
|--------|-----------|
| Formulaire (saisie ou édition) | `EntryScaffold` |
| Page de réglages ou liste configurable | `CatalogScreen` |
| En-tête : flèche, titre, action | `ScreenTopBar` (inclus dans les deux précédents) |
| Confirmation d’une perte de données | `ConfirmDialog` |
| Alerte ou prérequis manquant, avec un lien | `LutealNotice` |
| Liste vide | `LutealEmptyState` |

## Formulaire

- **Bas de page** : « Enregistrer » en bouton plein ; suppression en icône rouge à gauche, toujours confirmée (`EntryDeletion`).
- **`missing`** : dit ce qui empêche d’enregistrer. Jamais de bouton grisé sans explication.
- **`fields`** : toutes les valeurs modifiables. Quitter avec une valeur changée demande « Abandonner les modifications ? ».
- **`loaded`** : `false` tant que la valeur enregistrée n’est pas lue, pour ne pas l’écraser par un formulaire vide.
- État dans `rememberSaveable` : la saisie survit à une rotation et à un changement d’onglet.

Exception : le **récap du jour** enregistre chaque étape modifiée au changement de page et à la fermeture. Une étape seulement parcourue n’est pas enregistrée (elle noterait « pas de saignement »).

## Liste

- **`+`** en haut à droite ; une `LutealCard` par entrée ; toucher la carte ouvre l’édition.
- Pas d’action destructive sur la carte, pas de `AlertDialog` pour l’édition.
- **Médicaments** : pas de suppression, seulement **archiver**. **Substances** : ni l’un ni l’autre.

## Réglages

Pages déclarées dans `SettingsPage` (titre, icône, page parente). Pour ouvrir une page depuis un autre onglet : `openSettings(SettingsPage.X)` dans `LutealMainScaffold`.

## Choix de champs

| Besoin | Composant |
|--------|-----------|
| Une valeur parmi N (formulaire) | `SettingsDropdownField` |
| Plusieurs valeurs (formulaire / filtre multi) | `SettingsMultiSelectDropdown` |
| Peu d’options visibles | `FilterChip` + `FlowRow` |
| Date, heure | `DateField`, `TimeField`, `DateTimeField` |
