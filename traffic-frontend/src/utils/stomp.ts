type FrameHandler<T> = (payload: T) => void

interface Subscription<T> {
  destination: string
  id: string
  handler: FrameHandler<T>
}

export class SimpleStompClient {
  private socket: WebSocket | null = null
  private connectPromise: Promise<void> | null = null
  private subscriptions = new Map<string, Subscription<unknown>>()
  private frameBuffer = ''
  private connected = false
  private counter = 0

  constructor(private readonly url: string) {}

  connect() {
    if (this.connected) return Promise.resolve()
    if (this.connectPromise) return this.connectPromise

    this.connectPromise = new Promise((resolve, reject) => {
      this.socket = new WebSocket(this.url)
      this.socket.onopen = () => {
        this.sendRaw('CONNECT\naccept-version:1.2\nheart-beat:0,0\n\n\0')
      }
      this.socket.onmessage = (event) => {
        this.handleFrames(String(event.data), resolve)
      }
      this.socket.onerror = () => reject(new Error('WebSocket 连接失败'))
      this.socket.onclose = () => {
        this.connected = false
        this.connectPromise = null
      }
    })

    return this.connectPromise
  }

  async subscribe<T>(destination: string, handler: FrameHandler<T>) {
    await this.connect()
    const id = `sub-${++this.counter}`
    this.subscriptions.set(id, { destination, id, handler: handler as FrameHandler<unknown> })
    this.sendRaw(`SUBSCRIBE\nid:${id}\ndestination:${destination}\n\n\0`)
    return () => {
      this.subscriptions.delete(id)
      this.sendRaw(`UNSUBSCRIBE\nid:${id}\n\n\0`)
    }
  }

  disconnect() {
    if (!this.socket) return
    this.sendRaw('DISCONNECT\n\n\0')
    this.socket.close()
    this.socket = null
    this.connected = false
    this.connectPromise = null
  }

  isConnected() {
    return this.connected
  }

  private handleFrames(chunk: string, onConnected: () => void) {
    this.frameBuffer += chunk
    while (this.frameBuffer.includes('\0')) {
      const frameText = this.frameBuffer.slice(0, this.frameBuffer.indexOf('\0'))
      this.frameBuffer = this.frameBuffer.slice(this.frameBuffer.indexOf('\0') + 1)
      if (!frameText.trim()) continue
      const [headerBlock, body = ''] = frameText.split('\n\n')
      const lines = headerBlock.split('\n')
      const command = lines.shift()
      const headers = Object.fromEntries(
        lines.filter(Boolean).map((line) => {
          const index = line.indexOf(':')
          return [line.slice(0, index), line.slice(index + 1)]
        })
      )

      if (command === 'CONNECTED') {
        this.connected = true
        onConnected()
        continue
      }

      if (command === 'MESSAGE') {
        const subscription = this.subscriptions.get(headers.subscription)
        if (!subscription) continue
        try {
          subscription.handler(JSON.parse(body))
        } catch {
          subscription.handler(body as unknown)
        }
      }
    }
  }

  private sendRaw(frame: string) {
    if (this.socket?.readyState === WebSocket.OPEN) {
      this.socket.send(frame)
    }
  }
}
