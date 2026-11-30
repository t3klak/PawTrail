// Reference: GenAI see prompt 2 in report
package com.example.pawtrail.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.pawtrail.R
import com.example.pawtrail.model.DogsViewModel
import com.example.pawtrail.model.HomeViewModel
import com.example.pawtrail.model.TrailsViewModel
import com.example.pawtrail.model.WalkViewModel
import com.example.pawtrail.ui.DogsScreen
import com.example.pawtrail.ui.HomeScreen
import com.example.pawtrail.ui.LiveWalkScreen
import com.example.pawtrail.ui.SaveWalkScreen
import com.example.pawtrail.ui.TrailsScreen
import com.example.pawtrail.ui.WalkDetailsScreen


sealed class Screen(val route: String) {
    object Walks : Screen("walks")
    object Trails : Screen("trails") // Prompt 17
    object Dogs : Screen("dogs")
    object LiveWalk : Screen("live_walk")
    object SaveWalk : Screen("save_walk/{walkId}") {
        fun createRoute(walkId: Int) = "save_walk/$walkId"
    }
    object WalkDetails : Screen("walk_details/{walkId}") {
        fun createRoute(walkId: Int) = "walk_details/$walkId"
    }
}

// Changed in prompt 2: PawTrailApp with bottom bar navigation, top bar with back button, and NavHost routes
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PawTrailApp(
    homeViewModel: HomeViewModel,
    dogsViewModel: DogsViewModel,
    walkViewModel: WalkViewModel,
    trailsViewModel: TrailsViewModel // Prompt 17
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // Changed in prompt 17: Trails is a tab too (bottom bar, no back arrow)
    val isTabRoute = currentRoute == Screen.Walks.route ||
            currentRoute == Screen.Trails.route ||
            currentRoute == Screen.Dogs.route

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    val titleRes = when {
                        currentRoute == Screen.Walks.route -> R.string.app_name
                        currentRoute == Screen.Trails.route -> R.string.title_trails // Prompt 17
                        currentRoute == Screen.Dogs.route -> R.string.title_my_dogs
                        currentRoute == Screen.LiveWalk.route -> R.string.title_live_walk
                        currentRoute?.startsWith("save_walk") == true -> R.string.title_save_walk
                        currentRoute?.startsWith("walk_details") == true -> R.string.title_walk_details
                        else -> R.string.app_name
                    }
                    Text(
                        text = stringResource(id = titleRes),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                navigationIcon = {
                    if (!isTabRoute) {
                        IconButton(onClick = { navController.navigateUp() }) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_arrow_back),
                                contentDescription = stringResource(id = R.string.cd_back)
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            )
        },
        bottomBar = {
            if (isTabRoute) {
                NavigationBar {
                    NavigationBarItem(
                        selected = currentRoute == Screen.Walks.route,
                        onClick = {
                            if (currentRoute != Screen.Walks.route) {
                                navController.navigate(Screen.Walks.route) {
                                    popUpTo(navController.graph.startDestinationId) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        icon = {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_walk),
                                contentDescription = stringResource(id = R.string.title_walks)
                            )
                        },
                        label = { Text(text = stringResource(id = R.string.title_walks)) }
                    )
                    // Prompt 17: Trails tab, between Walks and My Dogs
                    NavigationBarItem(
                        selected = currentRoute == Screen.Trails.route,
                        onClick = {
                            if (currentRoute != Screen.Trails.route) {
                                navController.navigate(Screen.Trails.route) {
                                    popUpTo(navController.graph.startDestinationId) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        icon = {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_trail),
                                contentDescription = stringResource(id = R.string.title_trails)
                            )
                        },
                        label = { Text(text = stringResource(id = R.string.title_trails)) }
                    )
                    NavigationBarItem(
                        selected = currentRoute == Screen.Dogs.route,
                        onClick = {
                            if (currentRoute != Screen.Dogs.route) {
                                navController.navigate(Screen.Dogs.route) {
                                    popUpTo(navController.graph.startDestinationId) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        icon = {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_pets),
                                contentDescription = stringResource(id = R.string.title_my_dogs)
                            )
                        },
                        label = { Text(text = stringResource(id = R.string.title_my_dogs)) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Walks.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Walks.route) {
                HomeScreen(
                    viewModel = homeViewModel,
                    onStartWalkClick = { navController.navigate(Screen.LiveWalk.route) },
                    onWalkClick = { walkId -> navController.navigate(Screen.WalkDetails.createRoute(walkId)) },
                    onDogClick = { _ -> navController.navigate(Screen.Dogs.route) }
                )
            }
            // Prompt 17
            composable(Screen.Trails.route) {
                TrailsScreen(viewModel = trailsViewModel)
            }
            composable(Screen.Dogs.route) {
                DogsScreen(viewModel = dogsViewModel)
            }
            // Changed in prompt 8: Finish hands the walk to WalkViewModel and opens Save Walk.
            composable(Screen.LiveWalk.route) {
                LiveWalkScreen(onFinishWalk = { seconds, meters, route, steps ->
                    walkViewModel.finishWalk(seconds, meters, route, steps)
                    navController.navigate(Screen.SaveWalk.createRoute(-1)) {
                        // Remove Live Walk from the history, so Back from Save Walk goes home
                        popUpTo(Screen.LiveWalk.route) { inclusive = true }
                    }
                })
            }
            composable(
                route = Screen.SaveWalk.route,
                arguments = listOf(navArgument("walkId") { type = NavType.IntType })
            ) {
                // Changed in prompt 8: real Save Walk screen. walkId -1 = a new walk
                // (kept in the route so editing an existing walk can be added later).
                SaveWalkScreen(
                    viewModel = walkViewModel,
                    onSaved = { navController.popBackStack() },
                    onDiscard = { navController.popBackStack() }
                )
            }
            composable(
                route = Screen.WalkDetails.route,
                arguments = listOf(navArgument("walkId") { type = NavType.IntType })
            ) { backStackEntry ->
                val walkId = backStackEntry.arguments?.getInt("walkId") ?: -1
                // Prompt 17: is this walk already a trail? (live from Room)
                val isSavedAsTrail by remember(walkId) { trailsViewModel.isWalkSaved(walkId) }
                    .collectAsStateWithLifecycle(initialValue = false)
                // Changed in prompt 11: real Walk Details screen (view, edit, delete)
                // Changed in prompt 17: plus "Save as trail"
                WalkDetailsScreen(
                    walkId = walkId,
                    viewModel = walkViewModel,
                    isSavedAsTrail = isSavedAsTrail,
                    onSaveAsTrail = { walk, name -> trailsViewModel.saveWalkAsTrail(walk, name) },
                    onDeleted = { navController.popBackStack() }
                )
            }
        }
    }
}