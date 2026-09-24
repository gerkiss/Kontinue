package io.github.gerkiss.kontinue.core.helpers

import io.github.gerkiss.kontinue.core.BoundSortField
import io.github.gerkiss.kontinue.core.BoundSortPlan

fun boundPlan(vararg fields: BoundSortField<*>): BoundSortPlan = BoundSortPlan(fields.toList())
