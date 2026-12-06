@file:OptIn(ExperimentalUuidApi::class)

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import java.io.File
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

//TIP To <b>Run</b> code, press <shortcut actionId="Run"/> or
// click the <icon src="AllIcons.Actions.Execute"/> icon in the gutter.
@OptIn(ExperimentalUuidApi::class, ExperimentalSerializationApi::class)
fun main() {
    val splitQuestionListIntoBatches = SplitQuestionListIntoBatchesUseCase()

    val themeJsonString = File("src/main/resources/themes.json").readText()
    val themeList = Json.decodeFromString<List<PopulateThemeModel>>(themeJsonString)

//    val trafficRuleSectionString = File("src/main/resources/traffic_rule_section.json").readText()
//    val trafficRuleSectionList = Json.decodeFromString<List<PopulateTrafficRuleSectionModel>>(trafficRuleSectionString)
//    val updatedTrafficRuleSectionList = mutableListOf<PopulateTrafficRuleSectionModel>()

    val questionHintMatchList = parseQuestionHint(File("src/main/resources/question_hints_match.txt").readText())
    val pdrHintString = File("src/main/resources/pdr_hints.json").readText()
    val pdrHintList = Json.decodeFromString<List<PopulatedPdrHintModel>>(pdrHintString)
    val pdrHintPdrIdToIdMap = pdrHintList.associate { it.pdrId to it.id }

    val stageIds = mutableMapOf<String, Uuid>()
    val themeStageFiles = File("src/main/resources/stages_theme_files.txt").readText().split("\n")
    themeStageFiles.forEach { themeStageFile ->
        val themeStageText = File("src/main/resources/$themeStageFile").readText()
        val stageList = Json.decodeFromString<List<PopulateStageModel>>(themeStageText)
        val currentThemeStageIds = stageList.associate { stage ->
            val theme = themeList.find { theme ->
                theme.id == stage.themeId
            }
            val themeNumber = theme?.let {
                it.order.toString() + it.suborder?.let { suborder -> ".$suborder" }.orEmpty()
            }
            "${themeNumber}_${stage.order}" to Uuid.parse(stage.id)
        }
        stageIds.putAll(currentThemeStageIds)

    }

    val questionIds = mutableMapOf<String, Uuid>()
    val questionOptionIds = mutableMapOf<String, Uuid>()
    val questionHintIds = mutableMapOf<String, Uuid>()
    val themeQuestionFiles = File("src/main/resources/questions_theme_files.txt").readText().split("\n")
    themeQuestionFiles.forEach { themeQuestionFile ->
        val themeQuestionText = File("src/main/resources/$themeQuestionFile").readText()
        val questionList = Json.decodeFromString<List<PopulateQuestionModel>>(themeQuestionText)
        val currentThemeQuestionIds = questionList.associate { question ->
            val theme = themeList.find { theme ->
                theme.id == question.themeId
            }
            val themeNumber = theme?.let {
                it.order.toString() + it.suborder?.let { suborder -> ".$suborder" }.orEmpty()
            }
            "${themeNumber}_${question.order}" to Uuid.parse(question.id)
        }
        questionIds.putAll(currentThemeQuestionIds)

        questionList.forEach { question ->
            val theme = themeList.find { theme ->
                theme.id == question.themeId
            }
            val themeNumber = theme?.let {
                it.order.toString() + it.suborder?.let { suborder -> ".$suborder" }.orEmpty()
            }
            val questionIdKey = "${themeNumber}_${question.order}"
            val currentQuestionAnswerOptionIds = question.answerOptionList.associate { answerOption ->
                "${questionIdKey}_${answerOption.position}" to Uuid.parse(answerOption.id)
            }
            questionOptionIds.putAll(currentQuestionAnswerOptionIds)

            val originalThemeNumber = if (theme?.order == 33) "33" else themeNumber
            val originalQuestionIdKey = "${originalThemeNumber}_${question.sourceOrder}"
            val hintPositionIds = question.hintList.associate { "${originalQuestionIdKey}_${it.position}" to Uuid.parse(it.id) }
            questionHintIds.putAll(hintPositionIds)
        }
    }

    val themeWithImagesString = parseQuestionsWithImages(File("src/main/resources/question_images.txt").readText())
    val themeImageNameList = parseImageNames(File("src/main/resources/image_names.txt").readText())
    val themeImageTypeList = parseQuestionImageTypes(File("src/main/resources/question_images_type.txt").readText())
    val answersString = File("src/main/resources/answers.txt").readText().split("\n")

    val answerThemeRegex = Regex("""^(\d*.\d*):(.+)""")
    val answerPairRegex = Regex("""(\d+)-(\d+)""")
    val answerMap: MutableMap<String, Map<Int, Int>> = mutableMapOf()
    answersString.forEach { line ->
        if (answerThemeRegex.matches(line)) {
            val matchResult = answerThemeRegex.find(line)!!
            val themeId = matchResult.groupValues[1]
            val themeAnswers = answerPairRegex.findAll(matchResult.groupValues[2]).map {
                val (a, b) = it.destructured
                a.toInt() to b.toInt()
            }.toMap()
            answerMap[themeId] = themeAnswers
        }
    }

    val themes = mutableListOf<Theme>()
    var currentTheme: Theme? = null
    var currentTheme33Map: Map<String, Theme>? = null
    var currentThemeWithImages: ThemeImages? = null
    var currentThemeImageNames: ThemeImageNames? = null
    var currentThemeImageTypes: ThemeImageTypes? = null
    var currentQuestion: Question? = null

    val themeRegex = Regex("""^(\d+(.\d)?)\.\s+([A-ZА-ЯІЇЄҐ0-9\s'’\-(),]+)$""")
    val questionRegex = Regex("""^(\d+)\.\s+(.+)$""")
    val answerRegex = Regex("""^(\d+)\)\s+(.+)$""")

    val matchTheme33 = File("src/main/resources/match_theme_33.txt").readText()
    val parsedMatchTheme33 = parseMatchTheme(matchTheme33)

    val text = File("src/main/resources/pdr.txt")
        .readText()
        .replace("Водій білого автомобіля має перевагу у русі.».", "Водій білого автомобіля має перевагу у русі.")
        .replace("Транспортні засоби, що перевозять небезпечні вантажі.».", "Транспортні засоби, що перевозять небезпечні вантажі.")
        .replace("Проїхати перехрестя другим, давши дорогу тільки чорному автомобілю.».", "Проїхати перехрестя другим, давши дорогу тільки чорному автомобілю.")
        .replace("Якщо дитина досягла 12-річного віку.».", "Якщо дитина досягла 12-річного віку.")
        .replace("2.Наскільки це можливо нахиліть мотоцикл проти вітру.", "Наскільки це можливо нахиліть мотоцикл проти вітру.")
        .replace("Після замінигальмівнихколодокзодногобокунеобхідноперевірити тисквресиверах.", "Після заміни гальмівних колодок з одного боку необхідно перевірити тиск в ресиверах.")
        .replace("Різке зменшення ефективностігальмівногомеханізму.", "Різке зменшення ефективності гальмівного механізму.")
        .replace("Перегрів гальмівногомеханізму.", "Перегрів гальмівного механізму.")
        .replace("Зменшує величинуходупередньої осі.", "Зменшує величину ходу передньої осі.")
        .replace("Зменшує тиск вгальмівних камерахпередньої осі.", "Зменшує тиск в гальмівних камерах передньої осі.")
        .replace("Збільшення динаміки розгонуавтомобіля.", "Збільшення динаміки розгону автомобіля.")
        .replace("Збільшення швидкостіскидання зайвого тиску.", "Збільшення швидкості скидання зайвого тиску.")
        .replace(" підчас ", " під час ")
        .replace(" Гальмівнімеханізми ", " Гальмівні механізми ")
        .replace("", "")
    File("src/main/resources/pdr.txt").writeText(text)

    text.lines().forEach { line ->
        val trimmed = line.trim()

        when {
            // THEME
            "33. ДОРОЖНІ ЗНАКИ" == trimmed -> {
                currentTheme33Map = parsedMatchTheme33.keys.sorted().associate { themeOrder ->
                    val populateThemeModel = themeList.find { "${it.order}.${it.suborder}" == themeOrder }
                    val id = populateThemeModel?.id
                    themeOrder to Theme(
                        id = id?.let { Uuid.parse(id) },
                        order = themeOrder,
                        title = ""
                    )
                }
                currentThemeWithImages = themeWithImagesString.find { it.themeOrder == "33" }
                currentThemeImageNames = themeImageNameList.find { it.themeOrder == "33" }
                currentThemeImageTypes = themeImageTypeList.find { it.themeOrder == "33" }
                currentTheme33Map?.let { themes.addAll(it.values) }
                currentQuestion = null
                val match = themeRegex.find(trimmed)!!
                val title = match.groupValues[3].trim()
                val populateThemeModel = themeList.find { it.title == title }
                val id = populateThemeModel?.id
                currentTheme = Theme(
                    id = id?.let { Uuid.parse(id) },
                    order = match.groupValues[1].trim(),
                    title = title
                )
            }
            themeRegex.matches(trimmed) -> {
                val match = themeRegex.find(trimmed)!!
                val splitOrder = match.groupValues[1].trim().split(".")
                val order = splitOrder.first().toInt()
                val suborder = if (splitOrder.size > 1) splitOrder[1].toInt() else null
                val title = match.groupValues[3].trim()
                val populateThemeModel = themeList.find { it.order == order && it.suborder == suborder  }
                val id = populateThemeModel?.id
                currentTheme = Theme(
                    id = id?.let { Uuid.parse(id) },
                    order = match.groupValues[1].trim(),
                    title = title
                )
                val themeOrder = populateThemeModel?.let { model ->
                    model.order.toString() + (model.suborder?.let { ".$it" } ?: "")
                }
                currentThemeWithImages = themeWithImagesString.find { it.themeOrder == themeOrder }
                currentThemeImageNames = themeImageNameList.find { it.themeOrder == themeOrder }
                currentThemeImageTypes = themeImageTypeList.find { it.themeOrder == themeOrder }
                themes += currentTheme!!
                currentQuestion = null
                currentTheme33Map = null
            }

            // QUESTION
            questionRegex.matches(trimmed) -> {
                val match = questionRegex.find(trimmed)!!
                val sourceQuestionOrder = match.groupValues[1].toInt()
                var imageResId: String? = null
                var imageType: ImageType? = null
                currentThemeImageNames?.imageNames?.let { imageNames ->
                    if (imageNames.contains(sourceQuestionOrder)) {
                        imageResId = imageNames[sourceQuestionOrder]
                        imageType = currentThemeImageTypes?.imageTypeMap?.get(sourceQuestionOrder)
                    }
                }
                val questionTheme = if (currentTheme33Map == null) currentTheme else {
                    val questionThemeOrder = parsedMatchTheme33.filter { it.value.contains(sourceQuestionOrder) }.map { it.key }.first()
                    currentTheme33Map?.get(questionThemeOrder)
                }
                val currentQuestionOrder = if (currentTheme33Map == null) sourceQuestionOrder else questionTheme?.questions?.size?.plus(1) ?: 1
                val questionIdKey =  "${questionTheme?.order}_${currentQuestionOrder}"
                val questionId = questionIds[questionIdKey]
                currentQuestion = Question(
                    id = questionId ?: Uuid.random(),
                    sourceOrder = sourceQuestionOrder,
                    order = currentQuestionOrder,
                    text = match.groupValues[2].trim(),
                    imageResId = imageResId,
                    imageType = imageType
                )
                questionTheme?.questions?.add(currentQuestion!!)
            }

            // ANSWER
            answerRegex.matches(trimmed) -> {
                val match = answerRegex.find(trimmed)!!
                val sourceThemeId = currentTheme?.order
                val questionSourceOrder = currentQuestion?.sourceOrder
                val answerTheme = if (currentTheme33Map == null) currentTheme else {
                    val questionThemeOrder = parsedMatchTheme33.filter { it.value.contains(questionSourceOrder) }.map { it.key }.first()
                    currentTheme33Map?.get(questionThemeOrder)
                }
                val optionPosition = match.groupValues[1].toInt()
                val optionIdKey =  "${answerTheme?.order}_${currentQuestion?.order}_${optionPosition}"
                val optionId = questionOptionIds[optionIdKey]
                val answer = Answer(
                    id = optionId ?: Uuid.random(),
                    position = optionPosition,
                    text = match.groupValues[2].trim(),
                    isCorrect = answerMap[sourceThemeId]?.get(questionSourceOrder) == optionPosition
                )
                currentQuestion?.answerOptionList?.add(answer)
            }
        }

    }

    // HINT
    val hintIdsToUpload = questionHintMatchList.flatMap { it.trafficRuleSectionMap.values.flatten() }.distinct()
    val trafficRuleSectionList = pdrHintList
        .filter { hintIdsToUpload.contains(it.pdrId) }
        .map { PopulateTrafficRuleSectionModel(
            id = it.id,
            content = it.value
        ) }

//    themes.forEach { theme ->
//        theme.questions.forEach { question ->
//            questionHintMatchList
//                .find { it.themeOrder == currentTheme?.order }
//                ?.let { questionHint -> }
//        }
//
//    }

    val generatedQuestionData = themes.associate { theme ->
        val themeNumber = theme.order.replace(".", "_")
        val fileName = "questions_theme${themeNumber}.json"
        val originalThemeOrder = if (theme.order.startsWith("33.")) "33" else theme.order
        val questionHintMatchTheme = questionHintMatchList.find { it.themeOrder == originalThemeOrder }?.trafficRuleSectionMap
        val questions = theme.questions.map { question ->
            val hintList = questionHintMatchTheme?.get(question.sourceOrder)
                ?.mapIndexed { index, pdrId ->
                    val position = index.plus(1)
                    val hintId = questionHintIds["${originalThemeOrder}_${question.sourceOrder}_$position"]
                    val trafficRuleSectionId = pdrHintPdrIdToIdMap[pdrId]
                    PopulateQuestionHintModel(
                        id = (hintId ?: Uuid.random()).toString(),
                        trafficRuleSectionId = trafficRuleSectionId!!,
                        position = position
                    )
                }
                ?: emptyList()
            PopulateQuestionModel(
                id = question.id.toString(),
                themeId = theme.id.toString(),
                sourceOrder = question.sourceOrder,
                order = question.order,
                text = question.text,
                imageResId = question.imageResId,
                imageType = question.imageType?.toPopulatedModel(),
                answerOptionList = question.answerOptionList.map { answerOption ->
                    PopulateAnswerOptionModel(
                        id = answerOption.id.toString(),
                        position = answerOption.position,
                        text = answerOption.text,
                        isCorrect = answerOption.isCorrect
                    )
                },
                hintList = hintList
            )
        }
        fileName to questions
    }
    val prettyPrintJson = Json {
        prettyPrint = true
        prettyPrintIndent = "  "
    }
    generatedQuestionData.forEach { (fileName, questions) ->
        val questionsEncodedJson = prettyPrintJson.encodeToString(questions)
        File("src/main/resources/$fileName").writeText(questionsEncodedJson)
    }

    val generatedStageData = themes.associate { theme ->
        val themeNumber = theme.order.replace(".", "_")
        val fileName = "stages_theme${themeNumber}.json"
        val splitQuestionList = splitQuestionListIntoBatches(theme.questions)
        val stages = splitQuestionList.mapIndexed { index, questionList ->
            val stageOrder = index + 1
            val stageIdKey =  "${theme.order}_${stageOrder}"
            val stageId = stageIds[stageIdKey] ?: Uuid.random()
            val firstQuestionOrder = questionList.first().order
            val lastQuestionOrder = questionList.last().order
            PopulateStageModel(
                id = stageId.toString(),
                themeId = theme.id.toString(),
                order = stageOrder,
                type = PopulateStageType.REGULAR,
                questionRangeFrom = firstQuestionOrder,
                questionRangeTo = lastQuestionOrder,
                questionCount = lastQuestionOrder.minus(firstQuestionOrder).plus(1)
            )
        }

        val stageOrder = stages.size + 1
        val stageIdKey =  "${theme.order}_${stageOrder}"
        val stageId = stageIds[stageIdKey] ?: Uuid.random()
        val mistakesReviewStage = PopulateStageModel(
            id = stageId.toString(),
            themeId = theme.id.toString(),
            order = stageOrder,
            type = PopulateStageType.MISTAKES_REVIEW,
            questionRangeFrom = null,
            questionRangeTo = null,
            questionCount = 0
        )
        fileName to (stages + mistakesReviewStage)
    }

    generatedStageData.forEach { (fileName, questions) ->
        val questionsEncodedJson = prettyPrintJson.encodeToString(questions)
        File("src/main/resources/$fileName").writeText(questionsEncodedJson)
    }

    val updatedThemeList = themeList.map { populatedTheme ->
        val questionCount = themes.find { populatedTheme.id == it.id?.toString() }?.questions?.size ?: 0
        populatedTheme.copy(
            questionCount = questionCount
        )
    }
    val updatedThemeListEncodedJson = prettyPrintJson.encodeToString(updatedThemeList)
    File("src/main/resources/themes.json").writeText(updatedThemeListEncodedJson)

    val trafficRuleSectionListJson = prettyPrintJson.encodeToString(trafficRuleSectionList)
    File("src/main/resources/traffic_rule_sections.json").writeText(trafficRuleSectionListJson)
}

fun parseQuestionsWithImages(input: String): List<ThemeImages> {
    val lines = input.trim().lines()
    val themeRegex = Regex("""^(\d+(.\d)?):(.*)$""")

    return lines.mapNotNull { line ->
        val match = themeRegex.matchEntire(line) ?: return@mapNotNull null

        val themeId = match.groupValues[1]
        val raw = match.groupValues[3].trim()

        if (raw.isEmpty()) {
            ThemeImages(themeId, emptyList())
        } else {
            val questions = raw.split(",")
                .flatMap { part ->
                    if (part.contains("-")) {
                        val (start, end) = part.split("-").map { it.toInt() }
                        (start..end).toList()
                    } else {
                        listOf(part.toInt())
                    }
                }

            ThemeImages(themeId, questions)
        }
    }
}


fun parseImageNames(input: String): List<ThemeImageNames> {
    val lines = input.trim().lines()
    val themeRegex = Regex("""^(\d+(.\d)?):(.*)$""")

    return lines.mapNotNull { line ->
        val match = themeRegex.matchEntire(line) ?: return@mapNotNull null

        val themeId = match.groupValues[1]
        val raw = match.groupValues[3].trim()

        if (raw.isEmpty()) {
            ThemeImageNames(themeId, emptyMap())
        } else {
            val imageNames = raw.split(",")
                .associate { part ->
                    val (questionNumber, imageShortName) = part.split("-")
                    val imageName = if (imageShortName.contains("rs_")) {
                        imageShortName.replace("rs_", "road_sign_")
//                    } else if (imageShortName.contains("tl_")) {
//                        imageShortName.replace("tl_", "traffic_light")
//                    } else if (imageShortName.contains("is_")) {
//                        imageShortName.replace("is_", "identification_sign")
                    } else {
                        val themeOrder = themeId.replace(".", "_")
                        "image_t${themeOrder}_q${questionNumber.padStart(3, '0')}"
                    }
                    questionNumber.toInt() to imageName
                }
            ThemeImageNames(themeId, imageNames)
        }
    }
}

fun parseQuestionImageTypes(input: String): List<ThemeImageTypes> {
    val lines = input.trim().lines()
    val themeRegex = Regex("""^(\d+(.\d)?):(.*)$""")

    return lines.mapNotNull { line ->
        val match = themeRegex.matchEntire(line) ?: return@mapNotNull null

        val themeId = match.groupValues[1]
        val raw = match.groupValues[3]

        if (raw.isEmpty()) {
            ThemeImageTypes(themeId, emptyMap())
        } else {
            val imageTypeMap = raw.split(",")
                .associate { part ->
                val (questionNumber, imageTypeString) = part.split("-")
                if (imageTypeString != "i"
                    && imageTypeString != "rs"
                    && imageTypeString != "tl"
                    && imageTypeString != "is"
                ) {
                    throw RuntimeException("Wrong image type for question number $questionNumber: $imageTypeString")
                }
                questionNumber.toInt() to when (imageTypeString) {
                    "rs" -> ImageType.ROAD_SIGN
                    "tl" -> ImageType.TRAFFIC_LIGHT
                    "is" -> ImageType.IDENTIFICATION_SIGN
                    else -> ImageType.IMAGE
                }
//                    val originalImageName = "image_${imageNumber}.jpg"
//                    val newImageName = "image_t${themeId}_q${questionNumber.padStart(3, '0')}.jpg"
//                    val bytes = File("src/main/resources/original_images/${originalImageName}").readBytes()
//                    File("src/main/resources/renamed_images/${newImageName}").writeBytes(bytes)
            }
            ThemeImageTypes(themeId, imageTypeMap)
        }
    }
}

fun parseQuestionHint(input: String): List<QuestionHint> {
    val lines = input.trim().lines()
    val themeRegex = Regex("""^(\d+(.\d)?):(.*)$""")

    return lines.mapNotNull { line ->
        val match = themeRegex.matchEntire(line) ?: return@mapNotNull null

        val themeId = match.groupValues[1]
        val raw = match.groupValues[3]

        if (raw.isEmpty()) {
            QuestionHint(themeId, emptyMap())
        } else {
            val trafficRuleSectionMap = raw.split(",")
                .associate { part ->
                    val (questionNumber, trafficRuleSectionIdsString) = part.split("-")
                    val trafficRuleSectionIds = trafficRuleSectionIdsString.split("&")
                    questionNumber.toInt() to trafficRuleSectionIds
                }
            QuestionHint(themeId, trafficRuleSectionMap)
        }
    }
}

fun parseMatchTheme(input: String): Map<String, List<Int>> {
    val lines = input.trim().lines()
    val themeRegex = Regex("""^(\d+(.\d)?):(.*)$""")

    return lines.associate { line ->
        val match = themeRegex.matchEntire(line)!!

        val subThemeId = match.groupValues[1]
        val raw = match.groupValues[3].trim()

        val questions = raw.split(",")
            .flatMap { part ->
                if (part.contains("-")) {
                    val (start, end) = part.split("-").map { it.toInt() }
                    (start..end).toList()
                } else {
                    listOf(part.toInt())
                }
            }
        subThemeId to questions
    }
}

data class ThemeImages(
    val themeOrder: String,
    val questionsWithImage: List<Int>
)

data class ThemeImageNames(
    val themeOrder: String,
    val imageNames: Map<Int, String>
)

data class ThemeImageTypes(
    val themeOrder: String,
    val imageTypeMap: Map<Int, ImageType>
)


data class QuestionHint(
    val themeOrder: String,
    val trafficRuleSectionMap: Map<Int, List<String>>
)

enum class ImageType {
    IMAGE,
    ROAD_SIGN,
    TRAFFIC_LIGHT,
    IDENTIFICATION_SIGN
}

fun ImageType.toPopulatedModel(): PopulatedImageType {
    return when (this) {
        ImageType.IMAGE -> { PopulatedImageType.IMAGE }
        ImageType.ROAD_SIGN -> { PopulatedImageType.ROAD_SIGN }
        ImageType.TRAFFIC_LIGHT -> { PopulatedImageType.TRAFFIC_LIGHT }
        ImageType.IDENTIFICATION_SIGN -> { PopulatedImageType.IDENTIFICATION_SIGN }
    }
}

data class Theme(
    val id: Uuid?,
    val order: String,
    val title: String,
    val questions: MutableList<Question> = mutableListOf()
)

data class QuestionRange(
    val from: Int,
    val to: Int
)

data class Question(
    val id: Uuid,
    val sourceOrder: Int,
    val order: Int,
    val text: String,
    val imageResId: String? = null,
    val imageType: ImageType? = null,
    val answerOptionList: MutableList<Answer> = mutableListOf()
)

data class Answer(
    val id: Uuid,
    val position: Int,
    val text: String,
    val isCorrect: Boolean = false
)