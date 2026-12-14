# Vehicles BlueDeck recognizes today

Source: the VIN and model-name tables in `ui/screens/VehicleImages.kt` (11 Hyundai, 9 Kia). Any other vehicle on an account falls back to a generic vector (EV or non-EV).

| Brand | Model | Current artwork | Coverage |
|---|---|---|---|
| Hyundai | IONIQ 5 | Photo, 11 paints + recolor, top-down cabin (3 interiors) | Full |
| Hyundai | IONIQ 9 | Stock blue render | Image only |
| Hyundai | IONIQ 6 | Stock black render | Image only |
| Hyundai | Kona Electric | Stock orange render | Image only |
| Hyundai | Elantra | Stock blue render | Image only |
| Hyundai | Sonata | Stock white render | Image only |
| Hyundai | Tucson | Stock red render | Image only |
| Hyundai | Santa Fe | Stock red render | Image only |
| Hyundai | Palisade | Stock blue render | Image only |
| Hyundai | Santa Cruz | Stock blue render | Image only |
| Hyundai | Venue | Generic vector (no model art) | Placeholder |
| Kia | EV6 | Generic EV vector | Placeholder |
| Kia | EV9 | Generic EV vector | Placeholder |
| Kia | K4 | Generic vector | Placeholder |
| Kia | K5 | Generic vector | Placeholder |
| Kia | Seltos | Generic vector | Placeholder |
| Kia | Telluride | Generic vector | Placeholder |
| Kia | Carnival | Generic vector | Placeholder |
| Kia | Sorento | Generic vector | Placeholder |
| Kia | Sportage | Generic vector | Placeholder |

Coverage key: **Full** = photo per paint, paint recolor, top-down status and seat views. **Image only** = one bundled render, none of the redesigned views. **Placeholder** = cartoon vector.

The original BlueBridge/BlueDeck app shipped no Kia artwork either; Kias have always used the generic vectors.
