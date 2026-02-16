import type { MoveNode, Move, BoardState, GameData } from '@/types'
import { getInitialBoard, copyBoard } from './boardSetup'

export class MoveTree {
  private nodes: Map<string, MoveNode>
  private currentNodeId: string
  private rootNode: MoveNode

  constructor(gameData?: GameData) {
    this.nodes = new Map()
    
    if (gameData) {
      this.rootNode = gameData.rootNode
      this.currentNodeId = gameData.currentNodeId
      this.buildNodeMap(this.rootNode)
    } else {
      this.rootNode = this.createRootNode()
      this.currentNodeId = this.rootNode.id
      this.nodes.set(this.rootNode.id, this.rootNode)
    }
  }

  private buildNodeMap(node: MoveNode): void {
    this.nodes.set(node.id, node)
    node.children.forEach(child => this.buildNodeMap(child))
  }

  private createRootNode(): MoveNode {
    return {
      id: 'root',
      move: null,
      comment: '',
      position: getInitialBoard(),
      parent: null,
      children: [],
      side: 'red'
    }
  }

  getCurrentNode(): MoveNode {
    return this.nodes.get(this.currentNodeId)!
  }

  getRootNode(): MoveNode {
    return this.rootNode
  }

  getTree(): MoveNode {
    return this.rootNode
  }

  addMove(move: Move, comment: string = ''): string {
    const currentNode = this.getCurrentNode()
    
    // Check if this exact move already exists as a child
    const existingChild = currentNode.children.find(child => {
      if (!child.move) return false
      return child.move.from.x === move.from.x &&
             child.move.from.y === move.from.y &&
             child.move.to.x === move.to.x &&
             child.move.to.y === move.to.y
    })
    
    // If the move already exists, just navigate to it instead of creating a duplicate
    if (existingChild) {
      this.currentNodeId = existingChild.id
      return existingChild.id
    }
    
    // Create new node if it doesn't exist
    const newPosition = this.applyMove(currentNode.position, move)
    const newSide = currentNode.side === 'red' ? 'black' : 'red'
    
    const newNode: MoveNode = {
      id: this.generateId(),
      move,
      comment,
      position: newPosition,
      parent: currentNode.id,
      children: [],
      side: newSide
    }

    currentNode.children.push(newNode)
    this.nodes.set(newNode.id, newNode)
    this.currentNodeId = newNode.id

    return newNode.id
  }

  private applyMove(position: BoardState, move: Move): BoardState {
    const newBoard = copyBoard(position)
    const piece = newBoard.pieces[move.from.y][move.from.x]
    newBoard.pieces[move.to.y][move.to.x] = piece
    newBoard.pieces[move.from.y][move.from.x] = null
    newBoard.currentSide = position.currentSide === 'red' ? 'black' : 'red'
    return newBoard
  }

  goToNode(nodeId: string): boolean {
    if (this.nodes.has(nodeId)) {
      this.currentNodeId = nodeId
      return true
    }
    return false
  }

  goBack(): boolean {
    const currentNode = this.getCurrentNode()
    if (currentNode.parent) {
      this.currentNodeId = currentNode.parent
      return true
    }
    return false
  }

  goForward(childIndex: number = 0): boolean {
    const currentNode = this.getCurrentNode()
    if (currentNode.children.length > childIndex) {
      this.currentNodeId = currentNode.children[childIndex].id
      return true
    }
    return false
  }

  goToStart(): void {
    this.currentNodeId = this.rootNode.id
  }

  goToEnd(): void {
    let current = this.getCurrentNode()
    while (current.children.length > 0) {
      current = current.children[0]
    }
    this.currentNodeId = current.id
  }

  updateComment(nodeId: string, comment: string): void {
    const node = this.nodes.get(nodeId)
    if (node) {
      node.comment = comment
    }
  }

  deleteNode(nodeId: string): boolean {
    if (nodeId === this.rootNode.id) return false
    
    const node = this.nodes.get(nodeId)
    if (!node || !node.parent) return false

    const parent = this.nodes.get(node.parent)
    if (!parent) return false

    // Remove from parent's children
    parent.children = parent.children.filter(child => child.id !== nodeId)

    // Remove from map (including all descendants)
    this.removeNodeAndDescendants(node)

    // Move to parent if we're deleting current node
    if (this.currentNodeId === nodeId) {
      this.currentNodeId = parent.id
    }

    return true
  }

  private removeNodeAndDescendants(node: MoveNode): void {
    node.children.forEach(child => this.removeNodeAndDescendants(child))
    this.nodes.delete(node.id)
  }

  getMainLine(): MoveNode[] {
    const line: MoveNode[] = []
    let current: MoveNode | undefined = this.rootNode
    
    while (current) {
      line.push(current)
      current = current.children[0]
    }
    
    return line
  }

  getPathToNode(nodeId: string): MoveNode[] {
    const path: MoveNode[] = []
    let current = this.nodes.get(nodeId)
    
    while (current) {
      path.unshift(current)
      current = current.parent ? this.nodes.get(current.parent) : undefined
    }
    
    return path
  }

  getCurrentLine(): MoveNode[] {
    // Get path from root to current node (including any branches)
    const pathToCurrentNode = this.getPathToNode(this.currentNodeId)
    
    // Then continue from current node following first child until the end
    let current = this.getCurrentNode()
    while (current.children.length > 0) {
      current = current.children[0]
      pathToCurrentNode.push(current)
    }
    
    return pathToCurrentNode
  }

  private generateId(): string {
    return `node-${Date.now()}-${Math.random().toString(36).substr(2, 9)}`
  }

  toJSON(): GameData {
    return {
      info: {
        title: '新棋谱',
        redPlayer: '',
        blackPlayer: '',
        date: new Date().toISOString().split('T')[0]
      },
      rootNode: this.rootNode,
      currentNodeId: this.currentNodeId
    }
  }

  static fromJSON(data: GameData): MoveTree {
    return new MoveTree(data)
  }
}
