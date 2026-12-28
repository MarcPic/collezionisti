# 001: Schede e copie separate

Data: 28 dicembre 2026. Stato: accettata.

## Contesto

Più utenti possono possedere lo stesso pezzo, per esempio la stessa moneta, in condizioni diverse.
Se ognuno lo descrivesse per conto proprio, lo stesso pezzo avrebbe descrizioni diverse e sarebbe difficile trovare chi lo possiede.

## Scelta

- Il servizio **Catalogo** contiene gli elementi base, uguali per tutti: una sola scheda per ogni pezzo.
- Il servizio **Collezioni** contiene le copie degli utenti. Ogni copia rimanda a una scheda e aggiunge le proprie caratteristiche, per ora lo stato di conservazione.
- Un utente consulta il Catalogo, sceglie una scheda e la aggiunge alla propria collezione.

Il prezzo di vendita è escluso per ora.

## Conseguenze

- Da una scheda si trovano tutti gli utenti che possiedono quel pezzo: è la base per gli scambi.
- I dati di una copia stanno in due servizi, da collegare tramite l'identificatore della scheda.
- Un pezzo che non è nel Catalogo va aggiunto lì prima di poter entrare in una collezione.
- Resta da decidere chi può creare, modificare ed eliminare le schede (fase 2).
