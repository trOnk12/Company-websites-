import Foundation
import Shared

setvbuf(stdout, nil, _IONBF, 0)
let repo = Repo()
let mode = CommandLine.arguments.count > 1 ? CommandLine.arguments[1] : "types"

final class Screen: NSObject, Listener {
    let name: String
    init(_ name: String) { self.name = name }
    func onUser(user: User) {}
    deinit { print("deinit \(name)") }
}

switch mode {
case "types":
    print("ages:", type(of: repo.ages()), repo.ages())
    print("maybeAge:", type(of: repo.maybeAge() as Any), repo.maybeAge() as Any)
    print("address:", type(of: repo.address()))
    print("state:", type(of: repo.state()))
    print("users:", type(of: repo.users))
case "memory":
    do {
        let s = Screen("A")
        repo.hold(listener: s)
    }
    print("1. Swift dropped its reference")
    repo.release()
    print("2. Kotlin dropped its reference")
    Thread.sleep(forTimeInterval: 0.5)
    print("3. still no deinit until the Kotlin GC runs?")
    GcKt.collectGarbage()
    Thread.sleep(forTimeInterval: 0.5)
    print("4. after Kotlin GC")
case "checked":
    Task {
        do { _ = try await repo.loadChecked(id: -1) } catch { print("caught:", error) }
        exit(0)
    }
    RunLoop.main.run()
case "unchecked":
    Task {
        do { _ = try await repo.load(id: -1) } catch { print("caught:", error) }
        exit(0)
    }
    RunLoop.main.run()
case "crash":
    print(repo.crash())
default:
    print("unknown mode")
}
