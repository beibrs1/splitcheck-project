package com.splitcheck.app.ui.assistant

import com.splitcheck.app.domain.CurrencyConverter
import com.splitcheck.app.domain.DebtCalculator
import com.splitcheck.app.domain.MoneyParser
import com.splitcheck.app.domain.SplitCalculator
import com.splitcheck.app.domain.SpendingStats
import com.splitcheck.app.domain.model.Category
import com.splitcheck.app.domain.model.CategorySpending
import com.splitcheck.app.domain.model.Debt
import com.splitcheck.app.domain.model.Expense
import com.splitcheck.app.domain.model.Friend
import com.splitcheck.app.domain.model.RatesSnapshot
import java.math.BigDecimal
import java.math.RoundingMode

/** Нұсқаулық бөлімдері: көмекші де, «Нұсқаулық» экраны да осы тізімді қолданады. */
enum class HelpTopic { START, FRIENDS, EXPENSE, SPLIT, TIPS, CURRENCY, OFFLINE, SETTLE, SHARE, DELETE, SETTINGS }

data class AssistantData(
    val friends: List<Friend>,
    val expenses: List<Expense>,
    val rates: RatesSnapshot,
    val currency: String,
)

data class ExpenseDraft(
    val title: String,
    val amount: BigDecimal,
    val currency: String,
    val category: Category,
    val payer: Friend,
    val participants: List<Friend>,
)

sealed interface AssistantReply {
    data object Greeting : AssistantReply
    data object Unknown : AssistantReply
    data object NoExpenses : AssistantReply
    data object Failed : AssistantReply
    data class Help(val topic: HelpTopic) : AssistantReply
    data class Debts(val rows: List<Debt>, val names: Map<Long, String>, val currency: String, val missing: Set<String>) : AssistantReply
    data class Spent(val amount: BigDecimal, val currency: String, val category: Category?, val missing: Set<String>) : AssistantReply
    data class Top(val stats: List<CategorySpending>, val currency: String, val missing: Set<String>) : AssistantReply
    data class Converted(val amount: BigDecimal, val from: String, val result: BigDecimal, val to: String) : AssistantReply
    data class NoRate(val currencies: Set<String>) : AssistantReply
    data class Draft(val draft: ExpenseDraft) : AssistantReply
}

/**
 * Көмекшінің «миы»: сөйлемді сөздерге бөліп, ондағы соманы, валютаны, санатты және достардың атын табады.
 * Ережелерге негізделген, сондықтан интернетсіз жұмыс істейді және деректер телефоннан шықпайды.
 */
object AssistantEngine {

    fun reply(text: String, data: AssistantData): AssistantReply {
        // Соманы алып тастаймыз, әйтпесе «5 мың» дегендегі «мың» шығын атауына кіріп кетеді.
        val words = WORD.findAll(AMOUNT.replaceFirst(text, " ")).map { it.value }.toList()
        val tokens = words.map { it.lowercase() }
        val amount = findAmount(text)
        val category = tokens.firstNotNullOfOrNull(::categoryOf)
        val howIndex = tokens.indexOfFirst { it.matches(HOW) }
        val asksHow = howIndex >= 0 && tokens.getOrNull(howIndex + 1) !in setOf("much", "many")
        val topic = HELP.firstOrNull { (_, stems) -> tokens.any { it.matches(stems) } }?.first

        if (amount != null) {
            if (topic == HelpTopic.SETTLE || topic == HelpTopic.DELETE) return AssistantReply.Help(topic)
            val currencies = words.mapNotNull { currencyOf(it, data) }.distinct()
            val isQuestion = asksHow || tokens.any { it.matches(HOW_MUCH) }
            if (currencies.size > 1 || (currencies.size == 1 && isQuestion && category == null)) {
                return convert(amount, currencies.first(), currencies.getOrElse(1) { data.currency }, data)
            }
            return draft(words, tokens, amount, currencies.firstOrNull() ?: data.currency, category, data)
        }

        if (asksHow) return AssistantReply.Help(topic ?: HelpTopic.START)

        val person = tokens.firstNotNullOfOrNull { friendOf(it, data.friends) }
        if (person != null || tokens.any { it.matches(DEBT) }) return debts(person, data)
        if (tokens.any { it.matches(TOP) }) return top(data)
        if (tokens.any { it.matches(SPENT) } || (category != null && tokens.any { it.matches(HOW_MUCH) })) return spent(category, data)
        if (topic != null) return AssistantReply.Help(topic)
        if (tokens.any { it.matches(HELLO) }) return AssistantReply.Greeting
        return AssistantReply.Unknown
    }

    private fun debts(person: Friend?, data: AssistantData): AssistantReply {
        if (data.expenses.isEmpty()) return AssistantReply.NoExpenses
        val summary = DebtCalculator.calculate(data.expenses, CurrencyConverter(data.rates.perUsd), data.currency)
        val rows = summary.debts.filter { person == null || it.fromId == person.id || it.toId == person.id }
        if (rows.isEmpty() && summary.missingCurrencies.isNotEmpty()) return AssistantReply.NoRate(summary.missingCurrencies)
        return AssistantReply.Debts(rows, data.friends.associate { it.id to it.name }, data.currency, summary.missingCurrencies)
    }

    private fun spent(category: Category?, data: AssistantData): AssistantReply {
        val expenses = data.expenses.filter { !it.isSettlement && (category == null || it.category == category) }
        if (data.expenses.none { !it.isSettlement }) return AssistantReply.NoExpenses
        val missing = missing(expenses, data)
        if (expenses.isNotEmpty() && expenses.all { it.currency in missing }) return AssistantReply.NoRate(missing)
        val total = SpendingStats.totalSpent(expenses, CurrencyConverter(data.rates.perUsd), data.currency)
        return AssistantReply.Spent(total, data.currency, category, missing)
    }

    private fun top(data: AssistantData): AssistantReply {
        val expenses = data.expenses.filterNot { it.isSettlement }
        if (expenses.isEmpty()) return AssistantReply.NoExpenses
        val missing = missing(expenses, data)
        val stats = SpendingStats.byCategory(expenses, CurrencyConverter(data.rates.perUsd), data.currency)
        return if (stats.isEmpty()) AssistantReply.NoRate(missing) else AssistantReply.Top(stats.take(3), data.currency, missing)
    }

    private fun missing(expenses: List<Expense>, data: AssistantData): Set<String> {
        val converter = CurrencyConverter(data.rates.perUsd)
        return expenses.map { it.currency }.filterNot { converter.canConvert(it, data.currency) }.toSet()
    }

    private fun convert(amount: BigDecimal, from: String, to: String, data: AssistantData): AssistantReply {
        val result = CurrencyConverter(data.rates.perUsd).convert(amount, from, to)
            ?: return AssistantReply.NoRate(setOf(from, to).filterNot { it in data.rates.perUsd }.toSet())
        return AssistantReply.Converted(amount, from, result.setScale(SplitCalculator.SCALE, RoundingMode.HALF_UP), to)
    }

    private fun draft(
        words: List<String>,
        tokens: List<String>,
        amount: BigDecimal,
        currency: String,
        category: Category?,
        data: AssistantData,
    ): AssistantReply {
        val me = data.friends.firstOrNull { it.isMe } ?: return AssistantReply.Unknown
        val people = tokens.map { friendOf(it, data.friends) }
        val paidAt = tokens.indexOfFirst { it.matches(PAID) }
        val payer = when {
            paidAt < 0 || tokens.getOrNull(paidAt - 1) in ME_WORDS -> me
            else -> people.getOrNull(paidAt - 1) ?: people.getOrNull(paidAt + 1) ?: me
        }
        val mentioned = people.filterNotNull().filter { it != payer }.toSet()
        val participants = if (mentioned.isEmpty()) data.friends else data.friends.filter { it == me || it == payer || it in mentioned }

        val title = words.indices
            .filter { people[it] == null && currencyOf(words[it], data) == null && !tokens[it].matches(PAID) && tokens[it] !in FILLER }
            .joinToString(" ") { words[it] }
            .take(40).trim()
            .replaceFirstChar { it.uppercase() }
        return AssistantReply.Draft(ExpenseDraft(title, amount, currency, category ?: Category.OTHER, payer, participants))
    }

    private fun findAmount(text: String): BigDecimal? {
        val match = AMOUNT.find(text) ?: return null
        val value = MoneyParser.parse(match.groupValues[1]) ?: return null
        return if (match.groupValues[2].isEmpty()) value else value.multiply(BigDecimal(1000)).setScale(SplitCalculator.SCALE)
    }

    private fun categoryOf(token: String): Category? = CATEGORIES.firstOrNull { (_, stems) -> token.matches(stems) }?.first

    private fun currencyOf(word: String, data: AssistantData): String? {
        val token = word.lowercase()
        // Үш әріпті код тек бас әріппен жазылса ғана валюта: «try» деген жай сөз лира емес.
        return CURRENCIES.firstOrNull { (_, stems) -> token.matches(stems) }?.first ?: word.takeIf { it in data.rates.perUsd }
    }

    private fun friendOf(token: String, friends: List<Friend>): Friend? {
        val typed = latin(token)
        val others = friends.filterNot { it.isMe }.map { it to latin(it.name.lowercase().trim().substringBefore(' ')) }
        return (others.firstOrNull { it.second == typed } ?: others.firstOrNull { (_, name) ->
            // «Анна» → «Анной», «Айгерім» → «Айгеріммен»: жалғау қосылса да атын танимыз.
            val stem = if (name.length > 3 && name.last() in "aeiou") name.dropLast(1) else name
            stem.length >= 3 && typed.startsWith(stem) && typed.length <= name.length + 4
        })?.first
    }

    /** Атты латынға келтіреміз: достар тізіміндегі «Timur» мен жазылған «Тимур» бір адам. */
    private fun latin(text: String): String = buildString {
        text.forEach { char -> append(LETTERS[char] ?: char) }
    }.replace("kh", "h").replace('y', 'i').replace('q', 'k').replace('w', 'u')

    /** «=сөз» — дәл сәйкестік, қалғандары — сөздің басы (жалғаулар үшін). */
    private fun String.matches(stems: List<String>): Boolean =
        stems.any { if (it.startsWith("=")) this == it.drop(1) else startsWith(it) }

    private fun stems(text: String) = text.split(' ')

    private val WORD = Regex("""\p{L}+|[$€₽₸£]""")
    private val AMOUNT = Regex("""(\d{1,3}(?:[ \u00A0]\d{3})+(?!\d)(?:[.,]\d+)?|\d+(?:[.,]\d+)?)(?:\s*(мың|тыс\p{L}*|k|к)(?!\p{L}))?""", RegexOption.IGNORE_CASE)

    private val HOW = stems("қалай =как how =help помо көмек")
    private val HOW_MUCH = stems("қанша сколько =much канша")
    private val DEBT = stems("қарыз карыз берешек долг долж =owe =owes debt баланс balance")
    private val TOP = stems("қайда куда where көбі =көп больше =most")
    private val SPENT = stems("жұмса жумса шығын потра трат расход spen")
    private val HELLO = stems("сәлем салем привет здравствуй hello =hi")
    private val PAID = stems("төле толе заплат оплат платил =paid")
    private val ME_WORDS = setOf("я", "мен", "i")
    private val FILLER = setOf(
        "я", "мен", "i", "мы", "біз", "we", "с", "со", "и", "за", "на", "в", "бен", "пен", "және", "үшін", "with", "and", "for", "the", "a",
        "добавь", "запиши", "раздели", "қос", "жаз", "бөл", "add", "split",
    )

    private val CATEGORIES = listOf(
        Category.TRANSPORT to stems("такси taxi автобус =bus метро көлік транспорт transport бензин uber поезд пойыз"),
        Category.CAFE to stems("кафе кофе cafe coffee =чай =шай"),
        Category.FOOD to stems("тамақ =еда =еды =еду продукт азық обед ужин завтрак түскі food grocer lunch dinner пицц pizza суши sushi бургер burger донер ресторан мейрамхана"),
        Category.HOME to stems("=үй аренд жиль пәтер квартир коммунал =rent тұрғын"),
        Category.SHOPPING to stems("=зат покупк магазин дүкен одежд киім сатып shopping clothes"),
        Category.FUN to stems("кино cinema movie концерт concert боулинг демалыс отдых ойын билет театр =fun"),
        Category.TRAVEL to stems("саяхат поездк отел қонақ hotel travel =trip авиа ұшақ самол flight"),
    )

    private val CURRENCIES = listOf(
        "KZT" to stems("₸ =тг теңге тенге =kzt tenge"),
        "USD" to stems("$ =usd доллар dollar"),
        "EUR" to stems("€ =eur =евро =еуро =euro =euros"),
        "RUB" to stems("₽ =rub руб"),
        "GBP" to stems("£ =gbp"),
    )

    // Тәртібі маңызды: «бөлісу» (SHARE) сөзі «бөлу» (SPLIT) түбірінен бұрын тексеріледі.
    private val HELP = listOf(
        HelpTopic.SETTLE to stems("қайтар верну погас рассчит есептес settle repay return"),
        HelpTopic.DELETE to stems("жою жоя жойы өшір удал delete remove өзгерт измен =edit"),
        HelpTopic.SHARE to stems("бөліс подел share жібер отправ =send"),
        HelpTopic.TIPS to stems("шайпұл чаев =tip =tips"),
        HelpTopic.SPLIT to stems("бөл раздел дели split үлес процент пайыз percent"),
        HelpTopic.CURRENCY to stems("валют бағам курс currenc =rate =rates"),
        HelpTopic.OFFLINE to stems("интернет internet офлайн offline желі"),
        HelpTopic.SETTINGS to stems("тіл язык language =тема =тему theme қараңғы темн dark баптау настро setting"),
        HelpTopic.FRIENDS to stems("дос друг друз friend"),
        HelpTopic.EXPENSE to stems("шығын трат расход expense"),
    )

    private val LETTERS: Map<Char, String> = mapOf(
        'а' to "a", 'ә' to "a", 'б' to "b", 'в' to "v", 'г' to "g", 'ғ' to "g", 'д' to "d", 'е' to "e", 'ё' to "e", 'ж' to "zh",
        'з' to "z", 'и' to "i", 'й' to "i", 'к' to "k", 'қ' to "k", 'л' to "l", 'м' to "m", 'н' to "n", 'ң' to "n", 'о' to "o",
        'ө' to "o", 'п' to "p", 'р' to "r", 'с' to "s", 'т' to "t", 'у' to "u", 'ұ' to "u", 'ү' to "u", 'ф' to "f", 'х' to "h",
        'һ' to "h", 'ц' to "c", 'ч' to "ch", 'ш' to "sh", 'щ' to "sh", 'ъ' to "", 'ы' to "i", 'і' to "i", 'ь' to "", 'э' to "e",
        'ю' to "iu", 'я' to "ia",
    )
}
