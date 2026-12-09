package com.example.tools

import com.example.data.OrchidlandDicmData
import com.example.data.OrchidlandEdge
import com.example.data.OrchidlandNode
import kotlin.math.max
import kotlin.math.sqrt

data class NodeCentralityMetrics(
  val node: OrchidlandNode,
  val degree: Int,
  val degreeNorm: Double,
  val betweennessNorm: Double,
  val closenessNorm: Double,
  val eigenvectorNorm: Double,
  val isIsolated: Boolean,
)

data class SnaGraphSnapshot(
  val activeNodeCount: Int,
  val activeEdgeCount: Int,
  val connectedComponents: Int,
  val largestComponentRatio: Double,
  val topBridgeNodeId: String?,
  val highDegreeTrapNodeId: String?,
  val metrics: List<NodeCentralityMetrics>,
)

object DicmSnaEngine {

  fun analyze(
    isolatedNodeIds: Set<String> = emptySet(),
    nodes: List<OrchidlandNode> = OrchidlandDicmData.snaNodes,
    edges: List<OrchidlandEdge> = OrchidlandDicmData.snaEdges,
  ): SnaGraphSnapshot {
    val activeNodes = nodes.filter { it.id !in isolatedNodeIds }
    val activeIds = activeNodes.map { it.id }.toSet()
    val activeEdges = edges.filter { it.fromId in activeIds && it.toId in activeIds }

    val adjacency = mutableMapOf<String, MutableSet<String>>()
    nodes.forEach { adjacency[it.id] = mutableSetOf() }
    activeEdges.forEach { edge ->
      adjacency[edge.fromId]?.add(edge.toId)
      adjacency[edge.toId]?.add(edge.fromId)
    }

    val n = activeNodes.size
    val betweenness = computeBrandesBetweenness(activeNodes.map { it.id }, adjacency)
    val closeness = computeCloseness(activeNodes.map { it.id }, adjacency)
    val eigenvector = computeEigenvector(activeNodes.map { it.id }, adjacency)

    val maxDegreePossible = max(1, n - 1).toDouble()
    val metrics = nodes.map { node ->
      if (node.id in isolatedNodeIds) {
        NodeCentralityMetrics(
          node = node,
          degree = 0,
          degreeNorm = 0.0,
          betweennessNorm = 0.0,
          closenessNorm = 0.0,
          eigenvectorNorm = 0.0,
          isIsolated = true,
        )
      } else {
        val deg = adjacency[node.id]?.size ?: 0
        NodeCentralityMetrics(
          node = node,
          degree = deg,
          degreeNorm = (deg / maxDegreePossible).coerceIn(0.0, 1.0),
          betweennessNorm = betweenness[node.id] ?: 0.0,
          closenessNorm = closeness[node.id] ?: 0.0,
          eigenvectorNorm = eigenvector[node.id] ?: 0.0,
          isIsolated = false,
        )
      }
    }.sortedByDescending { it.betweennessNorm }

    val components = computeConnectedComponents(activeNodes.map { it.id }, adjacency)
    val largestSize = components.maxOfOrNull { it.size } ?: 0
    val largestRatio = if (nodes.isEmpty()) 0.0 else largestSize.toDouble() / nodes.size.toDouble()

    val topBridge = metrics.firstOrNull { !it.isIsolated }?.node?.id
    val highDegreeTrap = metrics
      .filter { !it.isIsolated }
      .maxByOrNull { it.degree }
      ?.node
      ?.id

    return SnaGraphSnapshot(
      activeNodeCount = activeNodes.size,
      activeEdgeCount = activeEdges.size,
      connectedComponents = components.size,
      largestComponentRatio = largestRatio,
      topBridgeNodeId = topBridge,
      highDegreeTrapNodeId = highDegreeTrap,
      metrics = metrics,
    )
  }

  private fun computeBrandesBetweenness(
    nodeIds: List<String>,
    adjacency: Map<String, Set<String>>,
  ): Map<String, Double> {
    val cb = nodeIds.associateWith { 0.0 }.toMutableMap()
    val n = nodeIds.size
    if (n < 3) return cb

    for (s in nodeIds) {
      val stack = ArrayDeque<String>()
      val predecessors = nodeIds.associateWith { mutableListOf<String>() }
      val sigma = nodeIds.associateWith { 0.0 }.toMutableMap()
      val dist = nodeIds.associateWith { -1 }.toMutableMap()

      sigma[s] = 1.0
      dist[s] = 0
      val queue = ArrayDeque<String>()
      queue.addLast(s)

      while (queue.isNotEmpty()) {
        val v = queue.removeFirst()
        stack.addLast(v)
        val dv = dist[v] ?: 0
        for (w in adjacency[v].orEmpty()) {
          if ((dist[w] ?: -1) < 0) {
            queue.addLast(w)
            dist[w] = dv + 1
          }
          if (dist[w] == dv + 1) {
            sigma[w] = (sigma[w] ?: 0.0) + (sigma[v] ?: 0.0)
            predecessors[w]?.add(v)
          }
        }
      }

      val delta = nodeIds.associateWith { 0.0 }.toMutableMap()
      while (stack.isNotEmpty()) {
        val w = stack.removeLast()
        for (v in predecessors[w].orEmpty()) {
          val sw = sigma[w] ?: 1.0
          val sv = sigma[v] ?: 0.0
          if (sw > 0.0) {
            delta[v] = (delta[v] ?: 0.0) + (sv / sw) * (1.0 + (delta[w] ?: 0.0))
          }
        }
        if (w != s) {
          cb[w] = (cb[w] ?: 0.0) + (delta[w] ?: 0.0)
        }
      }
    }

    // Undirected normalization: divide by (n - 1) * (n - 2)
    val normFactor = ((n - 1) * (n - 2)).toDouble()
    return cb.mapValues { (_, v) ->
      if (normFactor > 0.0) (v / normFactor).coerceIn(0.0, 1.0) else 0.0
    }
  }

  private fun computeCloseness(
    nodeIds: List<String>,
    adjacency: Map<String, Set<String>>,
  ): Map<String, Double> {
    val n = nodeIds.size
    if (n <= 1) return nodeIds.associateWith { 0.0 }
    return nodeIds.associateWith { start ->
      val dist = mutableMapOf(start to 0)
      val queue = ArrayDeque<String>()
      queue.addLast(start)
      while (queue.isNotEmpty()) {
        val v = queue.removeFirst()
        val dv = dist[v] ?: 0
        for (w in adjacency[v].orEmpty()) {
          if (w !in dist) {
            dist[w] = dv + 1
            queue.addLast(w)
          }
        }
      }
      val reachable = dist.size - 1
      val sumDist = dist.values.sum()
      if (reachable <= 0 || sumDist <= 0) {
        0.0
      } else {
        // Wasserman-Faust closeness for disconnected graphs
        ((reachable.toDouble() / (n - 1).toDouble()) * (reachable.toDouble() / sumDist.toDouble()))
          .coerceIn(0.0, 1.0)
      }
    }
  }

  private fun computeEigenvector(
    nodeIds: List<String>,
    adjacency: Map<String, Set<String>>,
  ): Map<String, Double> {
    if (nodeIds.isEmpty()) return emptyMap()
    var scores = nodeIds.associateWith { 1.0 / sqrt(nodeIds.size.toDouble()) }
    repeat(24) {
      val next = nodeIds.associateWith { id ->
        val neighborSum = adjacency[id].orEmpty().sumOf { nb -> scores[nb] ?: 0.0 }
        neighborSum + 0.05 * (scores[id] ?: 0.0)
      }
      val norm = sqrt(next.values.sumOf { it * it }).coerceAtLeast(1e-9)
      scores = next.mapValues { (_, v) -> v / norm }
    }
    val maxScore = scores.values.maxOrNull()?.coerceAtLeast(1e-9) ?: 1.0
    return scores.mapValues { (_, v) -> (v / maxScore).coerceIn(0.0, 1.0) }
  }

  private fun computeConnectedComponents(
    nodeIds: List<String>,
    adjacency: Map<String, Set<String>>,
  ): List<Set<String>> {
    val visited = mutableSetOf<String>()
    val components = mutableListOf<Set<String>>()
    for (id in nodeIds) {
      if (id in visited) continue
      val comp = mutableSetOf<String>()
      val queue = ArrayDeque<String>()
      queue.addLast(id)
      visited.add(id)
      while (queue.isNotEmpty()) {
        val curr = queue.removeFirst()
        comp.add(curr)
        for (nb in adjacency[curr].orEmpty()) {
          if (nb !in visited) {
            visited.add(nb)
            queue.addLast(nb)
          }
        }
      }
      components.add(comp)
    }
    return components
  }
}
