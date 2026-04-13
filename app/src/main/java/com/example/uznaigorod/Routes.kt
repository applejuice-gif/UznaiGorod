package com.example.uznaigorod

object Routes {
    val all = listOf(
        RouteData(
            id = 1,
            title = "Исторический центр",
            description = "Прогулка по старому Красноярску: купеческие особняки, первые улицы города и памятники истории.",
            category = "historical",
            distanceKm = 3.6f,
            durationHours = 2,
            xpReward = 150,
            points = listOf(
                RoutePoint(
                    name = "Часовня Параскевы Пятницы",
                    description = "Символ Красноярска, изображённый на десятирублёвой купюре",
                    latitude = 56.0236, longitude = 92.8595,
                    question = RouteQuestion(
                        question = "На какой купюре изображена эта часовня?",
                        type = QuestionType.CHOICE,
                        options = listOf("5 рублей", "10 рублей", "50 рублей", "100 рублей"),
                        correctOptionIndex = 1,
                        fact = "Часовня Параскевы Пятницы появилась на 10-рублёвой купюре в 1997 году. Первоначальная деревянная часовня была построена ещё в XVII веке казаками-основателями города."
                    )
                ),
                RoutePoint(
                    name = "Краеведческий музей",
                    description = "Один из старейших музеев Сибири в здании египетского стиля",
                    latitude = 56.0074, longitude = 92.8728,
                    question = RouteQuestion(
                        question = "В каком стиле построено здание Краеведческого музея?",
                        type = QuestionType.CHOICE,
                        options = listOf("Классицизм", "Египетский стиль", "Барокко", "Конструктивизм"),
                        correctOptionIndex = 1,
                        fact = "Здание построено в 1914 году и стилизовано под древнеегипетский храм — с колоннами и иероглифическими орнаментами. Это единственный музей в России с такой архитектурой."
                    )
                ),
                RoutePoint(
                    name = "Благовещенская церковь",
                    description = "Старейшая каменная церковь Красноярска",
                    latitude = 56.0098, longitude = 92.8664,
                    question = RouteQuestion(
                        question = "В каком году была построена эта церковь?",
                        type = QuestionType.NUMBER,
                        correctNumber = 1804,
                        numberTolerance = 5,
                        fact = "Благовещенская церковь построена в 1804 году и является старейшей каменной церковью Красноярска. До неё на этом месте стояла деревянная церковь XVII века."
                    )
                ),
                RoutePoint(
                    name = "Усадьба Гадалова",
                    description = "Особняк известного купца XIX века",
                    latitude = 56.0109, longitude = 92.8682,
                    question = RouteQuestion(
                        question = "Чем прославился купец Гадалов в Красноярске?",
                        type = QuestionType.CHOICE,
                        options = listOf("Строил дороги", "Открыл первый универмаг", "Основал театр", "Привёз паровоз"),
                        correctOptionIndex = 1,
                        fact = "Иван Гадалов открыл в Красноярске первый торговый дом — своего рода универмаг XIX века. Семья Гадаловых была одной из богатейших в Сибири и активно занималась благотворительностью."
                    )
                ),
                RoutePoint(
                    name = "Памятник Андрею Дубенскому",
                    description = "Основатель Красноярского острога",
                    latitude = 56.0119, longitude = 92.8671,
                    question = RouteQuestion(
                        question = "В каком году был основан Красноярский острог?",
                        type = QuestionType.NUMBER,
                        correctNumber = 1628,
                        numberTolerance = 3,
                        fact = "Красноярский острог основан в 1628 году казачьим сотником Андреем Дубенским. Город получил название от реки Кача, которую местные народы называли «Кызыл» — красная."
                    )
                )
            )
        )
    )
}