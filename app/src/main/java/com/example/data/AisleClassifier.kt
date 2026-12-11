package com.example.data

import java.text.Normalizer

object AisleClassifier {

    private val combiningMarksRegex = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val nonAlphanumericRegex = Regex("[^a-z0-9]+")

    // Specific multi-word phrases checked before single-word tokens
    private val phraseRules: List<Pair<String, String>> = listOf(
        // Limpieza
        "pastillas lavavajillas" to "Limpieza",
        "gel lavavajillas" to "Limpieza",
        "sal lavavajillas" to "Limpieza",
        "abrillantador lavavajillas" to "Limpieza",
        "bolsas de basura" to "Limpieza",
        "bolsas basura" to "Limpieza",
        "bolsa basura" to "Limpieza",
        "papel de cocina" to "Limpieza",
        "papel cocina" to "Limpieza",
        "papel aluminio" to "Limpieza",
        "papel de aluminio" to "Limpieza",
        "papel film" to "Limpieza",
        "film transparente" to "Limpieza",
        "rollo de cocina" to "Limpieza",
        // Higiene
        "papel higienico" to "Higiene",
        "gel de bano" to "Higiene",
        "gel de ducha" to "Higiene",
        "pasta de dientes" to "Higiene",
        "pasta dental" to "Higiene",
        "cepillo de dientes" to "Higiene",
        "hilo dental" to "Higiene",
        "crema hidratante" to "Higiene",
        "crema solar" to "Higiene",
        "protector solar" to "Higiene",
        "toallitas humedas" to "Higiene",
        "cuchilla de afeitar" to "Higiene",
        "espuma de afeitar" to "Higiene",
        // Despensa
        "aceite de oliva" to "Despensa",
        "aceite de girasol" to "Despensa",
        "tomate frito" to "Despensa",
        "tomate triturado" to "Despensa",
        "salsa de tomate" to "Despensa",
        "patatas fritas" to "Despensa",
        "frutos secos" to "Despensa",
        "crema de cacao" to "Despensa",
        "leche condensada" to "Despensa",
        "atun en lata" to "Despensa",
        "lata de atun" to "Despensa",
        "cafe en capsulas" to "Despensa",
        "arroz con leche" to "Lácteos",
        // Lácteos
        "queso rallado" to "Lácteos",
        "queso fresco" to "Lácteos",
        "queso crema" to "Lácteos",
        "crema de queso" to "Lácteos",
        "postre lacteo" to "Lácteos",
        "petit suisse" to "Lácteos",
        // Panadería
        "pan de molde" to "Panadería",
        "pan rallado" to "Panadería",
        "pan tostado" to "Panadería",
        "pan hamburguesa" to "Panadería",
        "pan perrito" to "Panadería",
        "masa pizza" to "Panadería",
        "masa de pizza" to "Panadería",
        "masa hojaldre" to "Panadería",
        // Carnes y pescado
        "pechuga de pollo" to "Carnes y pescado",
        "muslo de pollo" to "Carnes y pescado",
        "pechuga de pavo" to "Carnes y pescado",
        "carne picada" to "Carnes y pescado",
        "jamon serrano" to "Carnes y pescado",
        "jamon york" to "Carnes y pescado",
        "jamon cocido" to "Carnes y pescado",
        "lomo embuchado" to "Carnes y pescado",
        "atun fresco" to "Carnes y pescado",
        "palitos de cangrejo" to "Carnes y pescado",
        // Bebidas
        "agua mineral" to "Bebidas",
        "agua con gas" to "Bebidas",
        "coca cola" to "Bebidas",
        "zumo de naranja" to "Bebidas",
        "zumo de pina" to "Bebidas",
        "zumo de manzana" to "Bebidas",
        "tinto de verano" to "Bebidas",
        "red bull" to "Bebidas",
        // Congelados
        "patatas congeladas" to "Congelados",
        "verdura congelada" to "Congelados",
        "pescado congelado" to "Congelados",
        "pizza congelada" to "Congelados",
        "san jacobo" to "Congelados",
        // Fruta y verdura
        "judias verdes" to "Fruta y verdura",
        "tomate cherry" to "Fruta y verdura",
        "ensalada preparada" to "Fruta y verdura",
        "maiz dulce" to "Fruta y verdura",
    )

    private val keywordMap: Map<String, String> = buildMap {
        fun addAll(aisle: String, vararg words: String) {
            words.forEach { put(it, aisle) }
        }

        addAll(
            "Fruta y verdura",
            "fruta", "frutas", "verdura", "verduras", "hortaliza", "hortalizas",
            "manzana", "pera", "platano", "banana", "naranja", "mandarina", "limon",
            "lima", "fresa", "freson", "melon", "sandia", "uva", "kiwi", "pina",
            "mango", "aguacate", "melocoton", "nectarina", "ciruela", "cereza",
            "albaricoque", "granada", "papaya", "coco", "arandano", "frambuesa",
            "mora", "tomate", "lechuga", "cebolla", "ajo", "patata", "boniato",
            "zanahoria", "pimiento", "calabacin", "berenjena", "pepino", "brocoli",
            "coliflor", "repollo", "col", "espinaca", "acelga", "guisante",
            "champinon", "seta", "esparrago", "alcachofa", "puerro", "apio",
            "rabano", "calabaza", "perejil", "cilantro", "albahaca", "ensalada",
            "rucula", "canonigo", "chirimoya", "caqui", "nispero", "higo",
        )

        addAll(
            "Lácteos",
            "lacteo", "lacteos", "leche", "yogur", "yogurt", "danone", "activia",
            "actimel", "danonino", "oikos", "natilla", "natillas", "flan",
            "cuajada", "kefir", "bifidus", "queso", "requeson", "mozzarella",
            "parmesano", "cheddar", "philadelphia", "burrata", "mascarpone",
            "mantequilla", "margarina", "nata", "batido", "huevo", "huevos",
            "clara", "claras", "griego", "desnatado", "semidesnatado",
        )

        addAll(
            "Panadería",
            "pan", "barra", "baguette", "chapata", "bollo", "bolleria",
            "croissant", "cruasan", "napolitana", "ensaimada", "magdalena",
            "bizcocho", "muffin", "donut", "donuts", "berlina", "palmera",
            "rosquilla", "tarta", "pastel", "bimbo", "pico", "picos",
            "regana", "reganas", "colin", "colines", "tostada", "tostadas",
            "biscote", "biscotes", "brioche", "empanada", "empanadilla",
            "crujiente", "hogaza", "panecillo",
        )

        addAll(
            "Carnes y pescado",
            "carne", "pollo", "pavo", "cerdo", "ternera", "vacuno", "buey",
            "cordero", "conejo", "filete", "pechuga", "muslo", "alita", "alitas",
            "solomillo", "entrecot", "chuleta", "costilla", "lomo", "hamburguesa",
            "salchicha", "chorizo", "salchichon", "fuet", "morcilla", "bacon",
            "beicon", "panceta", "jamon", "mortadela", "embutido", "albondiga",
            "albondigas", "pate", "foie", "pescado", "marisco", "salmon",
            "merluza", "bacalao", "dorada", "lubina", "rape", "sardina",
            "boqueron", "trucha", "emperador", "gamba", "langostino", "calamar",
            "sepia", "pulpo", "mejillon", "almeja", "berberecho", "surimi",
            "gulas", "cangrejo", "longaniza", "butifarra", "chistorra",
        )

        addAll(
            "Congelados",
            "congelado", "congelada", "congelados", "congeladas", "helado",
            "polo", "tarrina", "magnum", "cornetto", "croqueta", "croquetas",
            "nugget", "nuggets", "lasana", "canelones", "pizza", "hielo",
            "cubito", "cubitos", "granizado", "sorbete",
        )

        addAll(
            "Limpieza",
            "limpieza", "limpiador", "limpiacristales", "quitagrasas", "kh7",
            "fairy", "finish", "somat", "calgon", "ariel", "skip", "wipp",
            "colon", "norit", "vernel", "mimosin", "detergente", "suavizante",
            "lejia", "amoniaco", "lavavajillas", "lavadora", "fregona", "escoba",
            "recogedor", "estropajo", "bayeta", "guante", "guantes",
            "insecticida", "ambientador", "desatascador", "harpic", "sanytol",
            "servilleta", "servilletas", "fregasuelos", "desinfectante",
        )

        addAll(
            "Higiene",
            "higiene", "aseo", "ducha", "champu", "acondicionador", "gel",
            "jabon", "desodorante", "rexona", "dove", "nivea", "colgate",
            "oral", "sensodyne", "listerine", "enjuague", "colutorio",
            "compresa", "tampon", "evax", "ausonia", "tampax", "protegeslip",
            "panal", "panales", "dodot", "toallita", "toallitas", "bastoncillo",
            "bastoncillos", "algodon", "tirita", "tiritas", "paracetamol",
            "ibuprofeno", "colonia", "perfume", "maquinilla", "cuchilla",
            "afeitar", "crema", "balsamo", "panuelo", "panuelos", "kleenex",
            "clinex", "mascarilla", "dentifrico",
        )

        addAll(
            "Bebidas",
            "agua", "bebida", "bebidas", "refresco", "cola", "cocacola",
            "pepsi", "fanta", "sprite", "kas", "7up", "trina", "nestea",
            "fuze", "aquarius", "powerade", "gatorade", "monster", "zumo",
            "nectar", "mosto", "horchata", "gaseosa", "tonica", "cerveza",
            "mahou", "estrella", "heineken", "amstel", "alhambra", "radler",
            "vino", "cava", "champan", "sidra", "vermut", "ginebra", "ron",
            "whisky", "vodka", "licor", "sangria", "casera",
        )

        addAll(
            "Despensa",
            "despensa", "arroz", "pasta", "macarron", "macarrones", "espagueti",
            "espaguetis", "tallarin", "tallarines", "fideo", "fideos", "lenteja",
            "lentejas", "garbanzo", "garbanzos", "alubia", "alubias", "judia",
            "legumbre", "legumbres", "harina", "levadura", "azucar", "sacarina",
            "edulcorante", "sal", "pimienta", "especia", "especias", "oregano",
            "comino", "pimenton", "canela", "vinagre", "aceite", "mayonesa",
            "ketchup", "mostaza", "alioli", "salsa", "soja", "caldo", "avecrem",
            "sopa", "pure", "conserva", "conservas", "lata", "latas", "atun",
            "aceituna", "aceitunas", "pepinillo", "pepinillos", "encurtido",
            "maiz", "cafe", "descafeinado", "nescafe", "capsula", "capsulas",
            "te", "infusion", "manzanilla", "tila", "cacao", "colacao",
            "nesquik", "chocolate", "nutella", "nocilla", "mermelada", "miel",
            "cereal", "cereales", "avena", "muesli", "galleta", "galletas",
            "oreo", "snack", "snacks", "nacho", "nachos", "palomitas", "pipas",
            "almendra", "almendras", "nuez", "nueces", "cacahuete", "cacahuetes",
            "avellana", "avellanas", "pistacho", "pistachos", "anacardo",
            "pasas", "chicle", "chicles", "caramelo", "caramelos", "gominola",
            "gominolas", "tortita", "tortitas", "tortilla",
        )
    }

    fun detectAisle(productName: String, customAisles: List<CustomAisle>): String {
        val baseAisle = detectAisle(productName)
        if (baseAisle.isEmpty() || customAisles.isEmpty()) return baseAisle

        customAisles.firstOrNull {
            it.baseKey.equals(baseAisle, ignoreCase = true) ||
                it.name.equals(baseAisle, ignoreCase = true)
        }?.let { return it.name }

        // If the matched aisle was removed, fall back to custom "Otros" or last aisle
        return customAisles.firstOrNull {
            it.baseKey.equals("Otros", ignoreCase = true) ||
                it.name.equals("Otros", ignoreCase = true)
        }?.name ?: customAisles.last().name
    }

    fun detectAisle(productName: String): String {
        val normalized = normalize(productName)
        if (normalized.isEmpty()) return ""

        // 1. Check specific multi-word phrases first
        for ((phrase, aisle) in phraseRules) {
            if (containsPhrase(normalized, phrase)) {
                return aisle
            }
        }

        // 2. Check individual tokens (exact and simple Spanish singular forms)
        val tokens = normalized.split(nonAlphanumericRegex).filter { it.isNotEmpty() }
        for (token in tokens) {
            keywordMap[token]?.let { return it }

            if (token.length >= 5 && token.endsWith("es")) {
                val singularEs = token.dropLast(2)
                keywordMap[singularEs]?.let { return it }
            }
            if (token.length >= 4 && token.endsWith("s")) {
                val singularS = token.dropLast(1)
                keywordMap[singularS]?.let { return it }
            }
        }

        return "Otros"
    }

    private fun normalize(raw: String): String {
        val decomposed = Normalizer.normalize(raw.trim().lowercase(), Normalizer.Form.NFD)
        return combiningMarksRegex.replace(decomposed, "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun containsPhrase(normalizedText: String, phrase: String): Boolean {
        if (normalizedText == phrase) return true
        val index = normalizedText.indexOf(phrase)
        if (index < 0) return false
        val beforeOk = index == 0 || !normalizedText[index - 1].isLetterOrDigit()
        val endIndex = index + phrase.length
        val afterOk = endIndex == normalizedText.length || !normalizedText[endIndex].isLetterOrDigit()
        return beforeOk && afterOk
    }
}
