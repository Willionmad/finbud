package app.finbud.core.money

/**
 * Opérations sur des entiers qui REFUSENT de déborder (V2_24 C.3, « dépassement vérifié »).
 *
 * Un `Long` va jusqu'à environ 92 millions de milliards de centimes. Au-delà, un calcul ordinaire
 * repartirait silencieusement dans les négatifs : ici, il s'arrête avec une erreur.
 */
internal object CalculVerifie {
    fun additionner(
        a: Long,
        b: Long,
    ): Long {
        val resultat = a + b
        // Débordement si a et b ont le même signe et que le résultat a l'autre.
        if ((a xor resultat) and (b xor resultat) < 0) throw ArithmeticException("Montant hors limites")
        return resultat
    }

    fun soustraire(
        a: Long,
        b: Long,
    ): Long {
        val resultat = a - b
        // Débordement si a et b ont des signes différents et que le résultat n'a pas celui de a.
        if ((a xor b) and (a xor resultat) < 0) throw ArithmeticException("Montant hors limites")
        return resultat
    }

    fun multiplier(
        a: Long,
        b: Long,
    ): Long {
        if (a == 0L || b == 0L) return 0L
        val resultat = a * b
        val debordement =
            (a == -1L && b == Long.MIN_VALUE) ||
                (b == -1L && a == Long.MIN_VALUE) ||
                resultat / b != a
        if (debordement) throw ArithmeticException("Montant hors limites")
        return resultat
    }

    fun opposer(a: Long): Long {
        if (a == Long.MIN_VALUE) throw ArithmeticException("Montant hors limites")
        return -a
    }

    /**
     * Division arrondie au plus proche ; une moitié exacte s'arrondit « vers le haut » en valeur absolue
     * (10,005 → 10,01 et -10,005 → -10,01 : même règle pour un remboursement que pour une dépense).
     * Proposition DA-017, à valider.
     */
    fun diviserArrondi(
        dividende: Long,
        diviseur: Long,
    ): Long {
        require(diviseur != 0L) { "Division par zéro" }
        // On se ramène à un diviseur positif (vérifié : Long.MIN_VALUE n'a pas d'opposé).
        val a = if (diviseur < 0) opposer(dividende) else dividende
        val b = if (diviseur < 0) opposer(diviseur) else diviseur
        val quotient = a / b
        val reste = a % b // même signe que a, et |reste| < b
        val resteAbsolu = if (reste < 0) -reste else reste
        // « |reste| ≥ b / 2 » écrit sans risque de débordement.
        val moitieAtteinte = resteAbsolu >= b - resteAbsolu
        return when {
            !moitieAtteinte -> quotient
            a < 0 -> quotient - 1
            else -> quotient + 1
        }
    }

    /** Division tronquée vers zéro : la part « exacte » sans le centime qui ne se partage pas. */
    fun diviserTronque(
        dividende: Long,
        diviseur: Long,
    ): Long {
        require(diviseur != 0L) { "Division par zéro" }
        if (dividende == Long.MIN_VALUE && diviseur == -1L) throw ArithmeticException("Montant hors limites")
        return dividende / diviseur
    }
}
