multiloader {
    setMREnvironment(mrEnvs.clientOnly)
    setCFEnvironment(cfEnvs.client)

    configureLoaders {
        if (isFabric) {
            addDependency(dependency = "net.fabricmc:fabric-loader:0.20.1")
            addDependency(
                dependency = "net.fabricmc.fabric-api:fabric-api:0.166.2+26.3",
                isPublishDepEnabled = true,
                isPublishDepRequired = true
            )
        }
    }
}