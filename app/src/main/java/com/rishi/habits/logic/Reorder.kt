package com.rishi.habits.logic

// Item at `from` moved to `to`; others shift. from == to returns the same order.
fun <T> List<T>.moved(from: Int, to: Int): List<T> {
    require(from in indices && to in indices) { "from $from / to $to out of range for size $size" }
    val list = toMutableList()
    list.add(to, list.removeAt(from))
    return list
}

// Today shows a subset. Visible ids take the slots the visible ids held in `all`; hidden ids keep their slots.
// Duplicates throw. Ids not in `all` (deleted meanwhile) are dropped.
fun mergeOrder(all: List<Long>, visibleInNewOrder: List<Long>): List<Long> {
    val visibleSet = visibleInNewOrder.filter { it in all }
    require(visibleSet.size == visibleSet.toSet().size) { "duplicate ids in visibleInNewOrder" }
    val queue = visibleSet.iterator()
    return all.map { if (it in visibleSet) queue.next() else it }
}

// New sort_order = index in `order`. Returns only ids whose value changes.
fun renumber(current: Map<Long, Int>, order: List<Long>): Map<Long, Int> =
    order.withIndex().filter { (i, id) -> current[id] != i }.associate { (i, id) -> id to i }
