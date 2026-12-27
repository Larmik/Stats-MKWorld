package fr.harmoniamk.statsmkworld.model.selectors

data class PenaltySelector(val penalty: PenaltyType, val isSelected: Boolean = false)

data class PenaltyType(val teamId: String, val amount: Int)
