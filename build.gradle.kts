multiloader {
    setMREnvironment(mrEnvs.clientOnly)
    setCFEnvironment(cfEnvs.client)

    configureLoaders {
        if (isFabric) {
            addDependency(
                dependency = getFabricApiDep(),
                isPublishDepEnabled = true,
                isPublishDepRequired = true
            )
        }
    }
}