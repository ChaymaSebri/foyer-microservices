# Gestion des blocs et des chambres

Projet individuel du DS Architecture des composants, issu du module Bloc de GL5-G5-foyer.

## Scénario métier

Affecter deux chambres à un bloc, puis vérifier leur affectation.

- bloc-service gère les blocs et vérifie que le bloc demandé existe.
- chambre-service gère les chambres et enregistre leur blocId.
- Chaque microservice métier possède sa propre base MySQL.

## Scénario de panne

Arrêter chambre-service avant de demander une nouvelle affectation. Vérifier que la réponse indique que le service est indisponible. Après redémarrage, vérifier que cette affectation est absente.
